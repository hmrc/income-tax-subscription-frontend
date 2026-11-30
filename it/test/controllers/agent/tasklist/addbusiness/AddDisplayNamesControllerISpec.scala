/*
 * Copyright 2026 HM Revenue & Customs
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

package controllers.agent.tasklist.addbusiness

import common.Constants.ITSASessionKeys
import connectors.stubs.{IncomeTaxSubscriptionConnectorStub, SessionDataConnectorStub}
import helpers.IntegrationTestConstants.AgentURI.globalCheckYourAnswersURI
import helpers.IntegrationTestConstants.{testNino, testUtr}
import helpers.IntegrationTestModels.{testBusiness, testUserDetails}
import helpers.agent.ComponentSpecBase
import helpers.agent.servicemocks.AuthStub
import models.agent.JourneyStep.SignUp
import models.common.SoleTraderBusinesses
import models.common.business.BusinessNameModel
import models.usermatching.UserDetailsModel
import play.api.http.Status.*
import play.api.libs.json.{JsString, Json}

class AddDisplayNamesControllerISpec extends ComponentSpecBase {

  private val businesses = Seq(
    testBusiness("business-1"),
    testBusiness("business-unique").copy(businessName = Some(BusinessNameModel("Unique business"))),
    testBusiness("business-2")
  )
  private val pageTitleSuffix = " - Sign up your clients for Making Tax Digital for Income Tax - GOV.UK"
  private val path = "/business/sole-trader-display-names"

  private def businessesWithDisplayNames(displayNames: Seq[String]): SoleTraderBusinesses =
    SoleTraderBusinesses(businesses.map(_.toSoleTraderBusiness)).updateBusinessNames(displayNames)

  private def stubJourney(): Unit = {
    AuthStub.stubAuthSuccess()
    SessionDataConnectorStub.stubGetAllSessionData(Map(
      ITSASessionKeys.NINO -> JsString(testNino),
      ITSASessionKeys.UTR -> JsString(testUtr),
      ITSASessionKeys.JourneyStateKey -> JsString(SignUp.key),
      ITSASessionKeys.UserDetailsKey -> Json.toJson(testUserDetails)
        (UserDetailsModel.encryptedFormat(sensitiveFormat))
    ))
  }

  s"GET ${routes.AddDisplayNamesController.show.url}" should {
    "show the display names page for businesses with duplicate names" in {
      stubJourney()
      IncomeTaxSubscriptionConnectorStub.stubSoleTraderBusinessesDetails(OK, businesses)

      val result = IncomeTaxSubscriptionFrontend.get(path)

      result must have(
        httpStatus(OK),
        pageTitle(messages("agent.business-display-name.title") + pageTitleSuffix)
      )
    }
  }

  s"POST ${routes.AddDisplayNamesController.submit.url}" should {
    "save distinct display names and redirect to check your answers" in {
      stubJourney()
      IncomeTaxSubscriptionConnectorStub.stubSoleTraderBusinessesDetails(OK, businesses)
      val expectedBusinesses = businessesWithDisplayNames(Seq("First business", "Second business"))
      IncomeTaxSubscriptionConnectorStub.stubSaveSoleTraderBusinesses()
      IncomeTaxSubscriptionConnectorStub.stubDeleteIncomeSourceConfirmation(OK)

      val result = IncomeTaxSubscriptionFrontend.post(path)(
        Map(
          "business-display-name[0]" -> Seq("First business"),
          "business-display-name[1]" -> Seq("Second business")
        )
      )

      result must have(
        httpStatus(SEE_OTHER),
        redirectURI(globalCheckYourAnswersURI)
      )
      IncomeTaxSubscriptionConnectorStub.verifySaveSoleTraderBusinesses(expectedBusinesses)
    }

    "reject duplicate display names" in {
      stubJourney()
      IncomeTaxSubscriptionConnectorStub.stubSoleTraderBusinessesDetails(OK, businesses)

      val result = IncomeTaxSubscriptionFrontend.post(path)(
        Map(
          "business-display-name[0]" -> Seq("Same business"),
          "business-display-name[1]" -> Seq("Same business")
        )
      )

      result must have(httpStatus(BAD_REQUEST))
      IncomeTaxSubscriptionConnectorStub.verifySaveSoleTraderBusinesses(
        businessesWithDisplayNames(Seq("Same business", "Same business")),
        count = 0
      )
    }
  }
}
