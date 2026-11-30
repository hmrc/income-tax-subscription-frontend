/*
 * Copyright 2018 HM Revenue & Customs
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package controllers.individual.matching

import common.Constants.ITSASessionKeys
import common.Constants.ITSASessionKeys.JourneyStateKey
import com.github.tomakehurst.wiremock.client.WireMock
import config.featureswitch.FeatureSwitch.ThrottlingFeature
import connectors.stubs.{IncomeTaxSubscriptionConnectorStub, SessionDataConnectorStub}
import helpers.IntegrationTestConstants.*
import helpers.IntegrationTestModels.{testBusiness, testMTDITEnrolmentKey}
import helpers.servicemocks.*
import helpers.servicemocks.GetITSAStatusStub.stubGetITSAStatus
import helpers.{ComponentSpecBase, SessionCookieCrumbler, WiremockHelper}
import models.common.business.*
import models.common.{OverseasPropertyModel, PropertyModel, SoleTraderBusinesses}
import models.individual.JourneyStep.PreSignUp
import models.prepop.{PrePopData, PrePopSelfEmployment}
import models.status.GetITSAStatus.NoStatus
import models.status.{GetITSAStatusModel, GetITSAStatusRequest}
import models.{DateModel, EligibilityStatus}
import play.api.http.Status.*
import play.api.libs.json.{Format, JsBoolean, JsString, Json}
import services.StartOfJourneyThrottleId
import uk.gov.hmrc.crypto.ApplicationCrypto
import uk.gov.hmrc.crypto.Sensitive.SensitiveString
import uk.gov.hmrc.crypto.SymmetricCryptoFactory.aesGcmCryptoFromConfig
import uk.gov.hmrc.crypto.json.JsonEncryption
import utilities.AccountingPeriodUtil
import utilities.SubscriptionDataKeys
import utilities.SubscriptionDataKeys.PrePopFlag

class HomeControllerISpec extends ComponentSpecBase with SessionCookieCrumbler {

  override def beforeEach(): Unit = {
    super.beforeEach()
    disable(ThrottlingFeature)
  }

  s"GET ${routes.HomeController.index.url}" must {
    "redirect to the login page" when {
      "the user is unauthenticated" in {
        AuthStub.stubUnauthorised()
        SessionDataConnectorStub.stubGetAllSessionData(Map(
          JourneyStateKey -> JsString(PreSignUp.key)
        ))

        stubMigrationAlreadyComplete()
        val res = IncomeTaxSubscriptionFrontend.indexPage()

        res must have(
          httpStatus(SEE_OTHER),
          redirectURI(basGatewaySignIn())
        )
      }
    }

    "redirect to home and add the pre sign up journey step into session" when {
      "the user has no journey state" in {
        AuthStub.stubAuthSuccess()

        SessionDataConnectorStub.stubSaveJourneyState()(OK)

        val res = IncomeTaxSubscriptionFrontend.get(
          uri = "/",
          includeSPSEntityId = false,
          includeState = false
        )

        res must have(
          httpStatus(SEE_OTHER),
          redirectURI(IndividualURI.baseURI)
        )
      }
    }

    "redirect to the no self assessment page" when {
      "a utr was not found on the users cred, in session or from citizen details" in {
        AuthStub.stubAuthNoUtr()
        SessionDataConnectorStub.stubGetAllSessionData(Map(
          JourneyStateKey -> JsString(PreSignUp.key)
        ))
        CitizenDetailsStub.stubCIDUserWithNoUtr(testNino)
        SessionDataConnectorStub.stubSaveSessionData(ITSASessionKeys.GET_ITSA_STATUS, testNino)(OK)

        stubMigrationAlreadyComplete()
        val res = IncomeTaxSubscriptionFrontend.indexPage()

        res must have(
          httpStatus(SEE_OTHER),
          redirectURI(IndividualURI.noSaURI)
        )
      }
    }

    "redirect to the start of journey throttle page" when {
      "the throttle is enabled and the user hit the limit" in {
        enable(ThrottlingFeature)

        AuthStub.stubAuthSuccess()
        SessionDataConnectorStub.stubSaveSessionData(ITSASessionKeys.UTR, testUtr)(OK)
        SessionDataConnectorStub.stubGetAllSessionData(Map(
          JourneyStateKey -> JsString(PreSignUp.key)
        ))
        ThrottlingStub.stubThrottle(StartOfJourneyThrottleId)(throttled = true)

        stubMigrationAlreadyComplete()
        val res = IncomeTaxSubscriptionFrontend.indexPage()

        res must have(
          httpStatus(SEE_OTHER),
          redirectURI(IndividualURI.startOfJourneyThrottleURI)
        )

        ThrottlingStub.verifyThrottle(StartOfJourneyThrottleId)()
      }
    }

    "redirect to the start of the claim enrolment journey" when {
      "the user is already signed up for MTD ITSA and has no enrolment" in {
        AuthStub.stubAuthSuccess()
        SessionDataConnectorStub.stubGetAllSessionData(Map(
          ITSASessionKeys.UTR -> JsString(testUtr),
          JourneyStateKey -> JsString(PreSignUp.key)
        ))
        SessionDataConnectorStub.stubSaveSessionData(ITSASessionKeys.UTR, testUtr)(OK)
        SessionDataConnectorStub.stubSaveSessionData(ITSASessionKeys.NINO, testNino)(OK)
        val noStatus = GetITSAStatusModel(NoStatus)
        SessionDataConnectorStub.stubSaveSessionData(ITSASessionKeys.GET_ITSA_STATUS, noStatus)(OK)
        SubscriptionStub.stubGetSubscriptionFound()
        EnrolmentStoreProxyStub.stubGetAllocatedEnrolmentStatus(testMTDITEnrolmentKey)(NO_CONTENT)
        stubGetITSAStatus(
          Json.toJson(GetITSAStatusRequest(testNino))
        )(OK, Json.toJson(noStatus))

        stubMigrationAlreadyComplete()
        val res = IncomeTaxSubscriptionFrontend.indexPage()

        res must have(
          httpStatus(SEE_OTHER),
          redirectURI(IndividualURI.claimEnrolmentSACredential)
        )
      }
    }

    "redirect to the ineligible to sign up page" when {
      "the user is ineligible to sign up for the current and next tax years" in {
        AuthStub.stubAuthSuccess()

        SessionDataConnectorStub.stubSaveSessionData(ITSASessionKeys.UTR, testUtr)(OK)

        SubscriptionStub.stubGetNoSubscription()

        SessionDataConnectorStub.stubGetAllSessionData(Map(
          ITSASessionKeys.ELIGIBILITY_STATUS -> Json.toJson(ineligibleStatus),
          ITSASessionKeys.JourneyStateKey -> JsString(PreSignUp.key)
        ))
        EligibilityStub.stubEligibilityResponseBoth(testNino, testUtr)(
          currentYearResponse = false,
          nextYearResponse = false,
          exemptionReason = None
        )
        SessionDataConnectorStub.stubSaveSessionData(ITSASessionKeys.ELIGIBILITY_STATUS, ineligibleStatus)(OK)
        stubMigrationAlreadyComplete()
        val res = IncomeTaxSubscriptionFrontend.indexPage()

        res must have(
          httpStatus(SEE_OTHER),
          redirectURI(IndividualURI.notEligibleURI)
        )
      }
    }

    "redirect to the check irsa enrolment route" when {
      "the user is eligible to sign up for both tax years" in {
        AuthStub.stubAuthSuccess()

        SessionDataConnectorStub.stubSaveSessionData(ITSASessionKeys.UTR, testUtr)(OK)

        SubscriptionStub.stubGetNoSubscription()

        SessionDataConnectorStub.stubGetAllSessionData(Map(
          ITSASessionKeys.ELIGIBILITY_STATUS -> Json.toJson(eligibleBothYears),
          ITSASessionKeys.JourneyStateKey -> JsString(PreSignUp.key)
        ))

        IncomeTaxSubscriptionConnectorStub.stubGetSubscriptionDetails(PrePopFlag, NO_CONTENT)
        PrePopStub.stubGetPrePop(testNino)(OK, Json.toJson(fullPrePopData))
        IncomeTaxSubscriptionConnectorStub.stubSavePrePopFlag()

        IncomeTaxSubscriptionConnectorStub.stubSaveSoleTraderBusinesses()
        IncomeTaxSubscriptionConnectorStub.stubSaveProperty(PropertyModel())
        IncomeTaxSubscriptionConnectorStub.stubSaveOverseasProperty(OverseasPropertyModel())
        IncomeTaxSubscriptionConnectorStub.stubDeleteIncomeSourceConfirmation(OK)

        stubMigrationAlreadyComplete()
        val res = IncomeTaxSubscriptionFrontend.indexPage()

        res must have(
          httpStatus(SEE_OTHER),
          redirectURI(routes.CheckIRSAEnrolmentController.show.url)
        )
        IncomeTaxSubscriptionConnectorStub.verifySaveSoleTraderBusinesses(
          SoleTraderBusinesses(selfEmploymentDetails.map(_.toSoleTraderBusiness))
        )
      }
    }

    "the user has legacy-encrypted businesses and no new encryption flag" should {
      "migrate the businesses, save them with the new encryption, then save the flag before continuing" in {
        AuthStub.stubAuthSuccess()

        stubEligibleIndividualJourney()

        IncomeTaxSubscriptionConnectorStub.stubGetAllSubscriptionDetails(
          OK,
          Json.obj(
            SubscriptionDataKeys.SoleTraderBusinessesKey -> legacyEncryptedBusinesses
          )
        )
        IncomeTaxSubscriptionConnectorStub.stubSaveSoleTraderBusinesses()
        IncomeTaxSubscriptionConnectorStub.stubSaveSubscriptionDetails[Boolean]("newEncryption", true)

        val res = IncomeTaxSubscriptionFrontend.indexPage()

        res must have(
          httpStatus(SEE_OTHER),
          redirectURI(routes.CheckIRSAEnrolmentController.show.url)
        )

        verifyBusinessesSavedWithAesGcm(legacyBusinesses)
      }
    }

    "the user already has the new encryption flag" should {
      "not rewrite the businesses or save the flag again" in {
        AuthStub.stubAuthSuccess()

        stubEligibleIndividualJourney()

        IncomeTaxSubscriptionConnectorStub.stubGetAllSubscriptionDetails(
          OK,
          Json.obj(
            SubscriptionDataKeys.SoleTraderBusinessesKey -> gcmEncryptedBusinesses,
            "newEncryption" -> JsBoolean(true)
          )
        )

        val res = IncomeTaxSubscriptionFrontend.indexPage()

        res must have(
          httpStatus(SEE_OTHER),
          redirectURI(routes.CheckIRSAEnrolmentController.show.url)
        )

        WiremockHelper.verifyPost(
          IncomeTaxSubscriptionConnectorStub.subscriptionUri(SubscriptionDataKeys.SoleTraderBusinessesKey),
          count = Some(0)
        )

        WiremockHelper.verifyPost(
          IncomeTaxSubscriptionConnectorStub.subscriptionUri("newEncryption"),
          count = Some(0)
        )
      }
    }

    "the user has other subscription data but no businesses" should {
      "save the flag without creating an empty businesses record" in {
        AuthStub.stubAuthSuccess()

        stubEligibleIndividualJourney()

        IncomeTaxSubscriptionConnectorStub.stubGetAllSubscriptionDetails(
          OK,
          Json.obj(PrePopFlag -> JsBoolean(true))
        )
        IncomeTaxSubscriptionConnectorStub.stubSaveSubscriptionDetails[Boolean]("newEncryption", true)
        
        val res = IncomeTaxSubscriptionFrontend.indexPage()

        res must have(
          httpStatus(SEE_OTHER),
          redirectURI(routes.CheckIRSAEnrolmentController.show.url)
        )

        WiremockHelper.verifyPost(
          IncomeTaxSubscriptionConnectorStub.subscriptionUri(SubscriptionDataKeys.SoleTraderBusinessesKey),
          count = Some(0)
        )
      }
    }

    "the user has no subscription data" should {
      "save the new encryption flag without writing an empty businesses record" in {
        AuthStub.stubAuthSuccess()

        stubEligibleIndividualJourney()

        IncomeTaxSubscriptionConnectorStub.stubGetAllSubscriptionDetails(NO_CONTENT)
        IncomeTaxSubscriptionConnectorStub.stubSaveSubscriptionDetails[Boolean]("newEncryption", true)
        
        val res = IncomeTaxSubscriptionFrontend.indexPage()

        res must have(
          httpStatus(SEE_OTHER),
          redirectURI(routes.CheckIRSAEnrolmentController.show.url)
        )

        WiremockHelper.verifyPost(
          IncomeTaxSubscriptionConnectorStub.subscriptionUri(SubscriptionDataKeys.SoleTraderBusinessesKey),
          count = Some(0)
        )
      }
    }

    "redirect to the check irsa enrolment route" when {
      "the user is eligible to sign up for next tax year only" in {
        AuthStub.stubAuthSuccess()

        SessionDataConnectorStub.stubSaveSessionData(ITSASessionKeys.UTR, testUtr)(OK)

        SubscriptionStub.stubGetNoSubscription()

        SessionDataConnectorStub.stubGetAllSessionData(Map(
          ITSASessionKeys.ELIGIBILITY_STATUS -> Json.toJson(eligibleNextYearOnly),
          ITSASessionKeys.JourneyStateKey -> JsString(PreSignUp.key)
        ))

        IncomeTaxSubscriptionConnectorStub.stubGetSubscriptionDetails(PrePopFlag, OK, JsBoolean(true))
        stubMigrationAlreadyComplete()
        val res = IncomeTaxSubscriptionFrontend.indexPage()

        res must have(
          httpStatus(SEE_OTHER),
          redirectURI(routes.CheckIRSAEnrolmentController.show.url)
        )
      }
    }

    "return an internal server error" when {
      "there was a problem when checking if the user is already signed up" in {
        AuthStub.stubAuthSuccess()
        SessionDataConnectorStub.stubSaveSessionData(ITSASessionKeys.UTR, testUtr)(OK)
        SessionDataConnectorStub.stubGetAllSessionData(Map(
          JourneyStateKey -> JsString(PreSignUp.key)
        ))

        SubscriptionStub.stubGetSubscriptionFail()
        stubMigrationAlreadyComplete()
        val res = IncomeTaxSubscriptionFrontend.indexPage()

        res must have(
          httpStatus(INTERNAL_SERVER_ERROR)
        )
      }

      "there was a problem when pre-populating the users income sources" in {
        AuthStub.stubAuthSuccess()

        SessionDataConnectorStub.stubGetAllSessionData(Map(
          ITSASessionKeys.UTR -> JsString(testUtr),
          JourneyStateKey -> JsString(PreSignUp.key)
        ))
        SessionDataConnectorStub.stubSaveSessionData(ITSASessionKeys.UTR, testUtr)(OK)

        SubscriptionStub.stubGetNoSubscription()

        SessionDataConnectorStub.stubGetAllSessionData(Map(
          ITSASessionKeys.ELIGIBILITY_STATUS -> Json.toJson(eligibleBothYears),
          JourneyStateKey -> JsString(PreSignUp.key)
        ))

        IncomeTaxSubscriptionConnectorStub.stubGetSubscriptionDetails(PrePopFlag, NO_CONTENT)
        PrePopStub.stubGetPrePop(testNino)(INTERNAL_SERVER_ERROR, Json.obj())

        stubMigrationAlreadyComplete()
        val res = IncomeTaxSubscriptionFrontend.indexPage()

        res must have(
          httpStatus(INTERNAL_SERVER_ERROR)
        )
      }
    }

    "add the users utr and name to session" when {
      "fetched from citizen details during the utr lookup" in {
        AuthStub.stubAuthNoUtr()

        SessionDataConnectorStub.stubGetAllSessionData(Map(
          JourneyStateKey -> JsString(PreSignUp.key)
        ))
        CitizenDetailsStub.stubCIDUserWithNinoAndUtrAndName(testNino, testUtr, testFirstName, testLastName)

        SessionDataConnectorStub.stubSaveSessionData(ITSASessionKeys.UTR, testUtr)(OK)

        SubscriptionStub.stubGetNoSubscription()

        SessionDataConnectorStub.stubGetAllSessionData(Map(
          ITSASessionKeys.ELIGIBILITY_STATUS -> Json.toJson(eligibleBothYears),
          ITSASessionKeys.JourneyStateKey -> JsString(PreSignUp.key)
        ))

        IncomeTaxSubscriptionConnectorStub.stubGetSubscriptionDetails(PrePopFlag, OK, JsBoolean(true))

        stubMigrationAlreadyComplete()
        val res = IncomeTaxSubscriptionFrontend.indexPage()

        res must have(
          httpStatus(SEE_OTHER),
          redirectURI(routes.CheckIRSAEnrolmentController.show.url)
        )

        val session: Map[String, String] = getSessionMap(res)

        session.get(ITSASessionKeys.FULLNAME) mustBe Some(s"$testFirstName $testLastName")
      }
    }
  }

  private def stubEligibleIndividualJourney(): Unit = {
    SessionDataConnectorStub.stubSaveSessionData(ITSASessionKeys.UTR, testUtr)(OK)

    SubscriptionStub.stubGetNoSubscription()

    SessionDataConnectorStub.stubGetAllSessionData(Map(
      ITSASessionKeys.ELIGIBILITY_STATUS -> Json.toJson(eligibleBothYears),
      JourneyStateKey -> JsString(PreSignUp.key)
    ))

    IncomeTaxSubscriptionConnectorStub.stubGetSubscriptionDetails(
      PrePopFlag,
      OK,
      JsBoolean(true)
    )
  }

  private def stubMigrationAlreadyComplete(): Unit = {
    IncomeTaxSubscriptionConnectorStub.stubGetAllSubscriptionDetails(
      OK,
      Json.obj("newEncryption" -> JsBoolean(true))
    )
  }

  private lazy val legacySensitiveFormat: Format[SensitiveString] = {
    JsonEncryption.sensitiveEncrypterDecrypter(SensitiveString.apply)(
      implicitly[Format[String]],
      app.injector.instanceOf[ApplicationCrypto].JsonCrypto
    )
  }

  private val legacyBusinessesModel = SoleTraderBusinesses(Seq(
    testBusiness("legacy-business").copy(
      businessName = Some(BusinessNameModel("Legacy business")),
      businessDisplayName = Some("Legacy display name")
    ).toSoleTraderBusiness
  ))

  private def legacyEncryptedBusinesses =
    Json.toJson(legacyBusinessesModel)(
      SoleTraderBusinesses.encryptedFormat(legacySensitiveFormat)
    )

  private def gcmEncryptedBusinesses =
    Json.toJson(legacyBusinessesModel)(
      SoleTraderBusinesses.encryptedFormat(sensitiveFormat)
    )

  private val legacyBusinesses = legacyBusinessesModel

  private def verifyBusinessesSavedWithAesGcm(expected: SoleTraderBusinesses): Unit = {
    val requests = WireMock.findAll(WireMock.postRequestedFor(
      WireMock.urlEqualTo(
        IncomeTaxSubscriptionConnectorStub.subscriptionUri(SubscriptionDataKeys.SoleTraderBusinessesKey)
      )
    ))
    
    requests.size() mustBe 1

    val gcmSensitiveFormat = JsonEncryption.sensitiveEncrypterDecrypter(SensitiveString.apply)(
      implicitly[Format[String]],
      aesGcmCryptoFromConfig("json.encryption.gcm", app.configuration.underlying)
    )

    Json.parse(requests.get(0).getBodyAsString)
      .as[SoleTraderBusinesses](SoleTraderBusinesses.encryptedFormat(gcmSensitiveFormat)) mustBe expected
  }

  lazy val ineligibleStatus: EligibilityStatus =
    EligibilityStatus(eligibleCurrentYear = false, eligibleNextYear = false, exemptionReason = None)

  lazy val eligibleNextYearOnly: EligibilityStatus =
    EligibilityStatus(eligibleCurrentYear = false, eligibleNextYear = true, exemptionReason = None)

  lazy val eligibleBothYears: EligibilityStatus =
    EligibilityStatus(eligibleCurrentYear = true, eligibleNextYear = true, exemptionReason = None)

  lazy val fullPrePopData: PrePopData = PrePopData(
    selfEmployment = Some(Seq(prePopSelfEmployment))
  )

  lazy val prePopSelfEmployment: PrePopSelfEmployment = PrePopSelfEmployment(
    name = Some("test-name"),
    trade = Some("test-trade"),
    address = Some(Address(
      lines = Seq("1 long road"),
      postcode = Some("ZZ1 1ZZ"),
      country = Some(Country("GB", "United Kingdom"))
    )),
    startDate = Some(DateModel.dateConvert(AccountingPeriodUtil.getStartDateLimit))
  )

  lazy val selfEmploymentDetails: Seq[SelfEmploymentData] = Seq(
    prePopSelfEmployment.toSelfEmploymentData("test-uuid")
  )

}