/*
 * Copyright 2024 HM Revenue & Customs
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

package services

import common.Constants.ITSASessionKeys
import connectors.SessionDataConnector
import connectors.httpparser.DeleteSessionDataHttpParser.DeleteSessionDataResponse
import connectors.httpparser.SaveSessionDataHttpParser
import connectors.httpparser.SaveSessionDataHttpParser.{SaveSessionDataResponse, SaveSessionDateResponseMultiple, SaveSessionDataFailure}
import models.*
import models.individual.claimenrolment.ClaimEnrolmentOrigin
import models.status.MandationStatusModel
import models.usermatching.UserDetailsModel
import play.api.libs.json.*
import uk.gov.hmrc.http.HeaderCarrier
import utilities.SensitiveStringProvider

import java.time.LocalDate
import javax.inject.{Inject, Singleton}
import scala.concurrent.{ExecutionContext, Future}

@Singleton
class SessionDataService @Inject()(sessionDataConnector: SessionDataConnector,
                                   sensitiveStringProvider: SensitiveStringProvider) {

  def getAllSessionData()(implicit hc: HeaderCarrier, ec: ExecutionContext): Future[SessionData] = {
    sessionDataConnector.getAllSessionData().map {
      case Right(value) => SessionData(value.getOrElse(Map()))
      case _ => SessionData()
    }
  }
  
  def saveReference(reference: String)(implicit hc: HeaderCarrier): Future[SaveSessionDataResponse] = {
    sessionDataConnector.saveSessionData[String](ITSASessionKeys.REFERENCE, reference)
  }

  def deleteReference(implicit hc: HeaderCarrier): Future[DeleteSessionDataResponse] = {
    sessionDataConnector.deleteSessionData(ITSASessionKeys.REFERENCE)
  }

  def deleteSessionAll(implicit hc: HeaderCarrier): Future[DeleteSessionDataResponse] = {
    sessionDataConnector.deleteAllSessionData
  }

  def saveThrottlePassed(throttle: Throttle)(implicit hc: HeaderCarrier): Future[SaveSessionDataResponse] = {
    sessionDataConnector.saveSessionData[Boolean](ITSASessionKeys.throttlePassed(throttle), true)
  }

  def saveMandationStatus(mandationStatus: MandationStatusModel)(implicit hc: HeaderCarrier): Future[SaveSessionDataResponse] = {
    sessionDataConnector.saveSessionData(ITSASessionKeys.MANDATION_STATUS, Json.toJson(mandationStatus))
  }

  def saveSignedUpDate(date: LocalDate)(implicit hc: HeaderCarrier): Future[SaveSessionDataResponse] = {
    sessionDataConnector.saveSessionData(ITSASessionKeys.SIGNED_UP_DATE, Json.toJson(date))
  }

  def saveEligibilityStatus(eligibilityStatus: EligibilityStatus)(implicit hc: HeaderCarrier): Future[SaveSessionDataResponse] = {
    sessionDataConnector.saveSessionData(ITSASessionKeys.ELIGIBILITY_STATUS, Json.toJson(eligibilityStatus))
  }

  def saveNino(nino: String)(implicit hc: HeaderCarrier): Future[SaveSessionDataResponse] = {
    sessionDataConnector.saveSessionData(ITSASessionKeys.NINO, nino)
  }

  def saveUTR(utr: String)(implicit hc: HeaderCarrier): Future[SaveSessionDataResponse] = {
    sessionDataConnector.saveSessionData(ITSASessionKeys.UTR, utr)
  }

  def saveMTDITID(mtditid: String)(implicit hc: HeaderCarrier): Future[SaveSessionDataResponse] = {
    sessionDataConnector.saveSessionData(ITSASessionKeys.MTDITID, mtditid)
  }

  def saveSoftwareStatus(softwareStatus: YesNo)(implicit hc: HeaderCarrier): Future[SaveSessionDataResponse] = {
    sessionDataConnector.saveSessionData(ITSASessionKeys.HAS_SOFTWARE, Json.toJson(softwareStatus))
  }

  def saveEmailPassed(emailPassed: Boolean)(implicit hc: HeaderCarrier): Future[SaveSessionDataResponse] = {
    sessionDataConnector.saveSessionData(ITSASessionKeys.EMAIL_PASSED, JsBoolean(emailPassed))
  }

  def saveClaimEnrolmentOrigin(origin: ClaimEnrolmentOrigin)(implicit hc: HeaderCarrier): Future[SaveSessionDataResponse] = {
    sessionDataConnector.saveSessionData(ITSASessionKeys.CLAIM_ENROLMENT_ORIGIN, origin)
  }

  def saveSubmissionStatus(status: SubmissionStatus)(implicit hc: HeaderCarrier): Future[SaveSessionDataResponse] = {
    sessionDataConnector.saveSessionData(ITSASessionKeys.SUBMISSION_STATUS, status)
  }

  def deleteSubmissionStatus(implicit hc: HeaderCarrier): Future[DeleteSessionDataResponse] = {
    sessionDataConnector.deleteSessionData(ITSASessionKeys.SUBMISSION_STATUS)
  }

  def saveJourneyStep(state: JourneyStep)(implicit hc: HeaderCarrier): Future[SaveSessionDataResponse] = {
    sessionDataConnector.saveSessionData(ITSASessionKeys.JourneyStateKey, state.key)
  }

  def saveUserDetails(userDetails: UserDetailsModel)(implicit hc: HeaderCarrier): Future[SaveSessionDataResponse] = {
    sessionDataConnector.saveSessionData(ITSASessionKeys.UserDetailsKey, userDetails)(implicitly,
      UserDetailsModel.encryptedFormat(sensitiveStringProvider.sensitiveFormat))
  }

  def deleteUserDetails(implicit hc: HeaderCarrier): Future[DeleteSessionDataResponse] = {
    sessionDataConnector.deleteSessionData(ITSASessionKeys.UserDetailsKey)
  }

  def deleteMRDITID(implicit hc: HeaderCarrier): Future[DeleteSessionDataResponse] = {
    sessionDataConnector.deleteSessionData(ITSASessionKeys.MTDITID)
  }
  
  def saveFailedClientMatching(failureCount: Int)(implicit hc: HeaderCarrier): Future[SaveSessionDataResponse] = {
    sessionDataConnector.saveSessionData(ITSASessionKeys.FailedClientMatching, failureCount)
  }

  def fetchFailedClientMatching()(implicit hc: HeaderCarrier, ec: ExecutionContext): Future[Option[Int]] = {
    sessionDataConnector.getSessionData[Int](ITSASessionKeys.FailedClientMatching).map {
      case Right(value) => value
      case Left(_) => None
    }
  }
  
  def deleteFailedClientMatching(implicit hc: HeaderCarrier): Future[DeleteSessionDataResponse] = {
    sessionDataConnector.deleteSessionData(ITSASessionKeys.FailedClientMatching)
  }

  private def saveMultipleHelper[A](inputParam: Option[A], saveMethod: A => Future[SaveSessionDataResponse])
                                   (implicit hc: HeaderCarrier, ec: ExecutionContext): Future[Option[SaveSessionDataFailure]] = {
    inputParam match {
      case Some(value) => saveMethod(value).map(_.left.toOption)
      case None => Future.successful(None)
    }
  }

  def saveMultipleSessionItems(sessionItems: MultipleSessionItems)
                              (implicit hc: HeaderCarrier, ec: ExecutionContext): Future[SaveSessionDateResponseMultiple] = {
    for {
      referenceError <- saveMultipleHelper(sessionItems.reference, saveReference)
      throttleError <- saveMultipleHelper(sessionItems.throttle, saveThrottlePassed)
      mandationStatusError <- saveMultipleHelper(sessionItems.mandationStatus, saveMandationStatus)
      signedUpDateError <- saveMultipleHelper(sessionItems.signedUpDate, saveSignedUpDate)
      eligibilityStatusError <- saveMultipleHelper(sessionItems.eligibilityStatus, saveEligibilityStatus)
      ninoError <- saveMultipleHelper(sessionItems.nino, saveNino)
      utrError <- saveMultipleHelper(sessionItems.utr, saveUTR)
      mtditidError <- saveMultipleHelper(sessionItems.mtditid, saveMTDITID)
      emailPassedError <- saveMultipleHelper(sessionItems.emailPassed, saveEmailPassed)
      claimEnrolmentOriginError <- saveMultipleHelper(sessionItems.claimEnrolmentOrigin, saveClaimEnrolmentOrigin)
      submissionStatusError <- saveMultipleHelper(sessionItems.submissionStatus, saveSubmissionStatus)
      journeyStepError <- saveMultipleHelper(sessionItems.journeyStep, saveJourneyStep)
      userDetailsError <- saveMultipleHelper(sessionItems.userDetails, saveUserDetails)
      failedClientMatchingError <- saveMultipleHelper(sessionItems.failureCount, saveFailedClientMatching)
    } yield {
      val errorsList = List(referenceError, throttleError, mandationStatusError, signedUpDateError, eligibilityStatusError,
        ninoError, utrError, mtditidError, emailPassedError, claimEnrolmentOriginError, submissionStatusError,
        journeyStepError, userDetailsError, failedClientMatchingError).flatten
      if (errorsList.isEmpty) then {
        Right(SaveSessionDataHttpParser.SaveSessionDataSuccessResponse)
      } else {
        Left(errorsList)
      }
    }
  }
}

case class MultipleSessionItems(reference: Option[String] = None, throttle: Option[Throttle] = None,
                                mandationStatus: Option[MandationStatusModel] = None,
                                signedUpDate: Option[LocalDate] = None,
                                eligibilityStatus: Option[EligibilityStatus] = None, nino: Option[String] = None,
                                utr: Option[String] = None, mtditid: Option[String] = None,
                                softwareStatus: Option[YesNo] = None, emailPassed: Option[Boolean] = None,
                                claimEnrolmentOrigin: Option[ClaimEnrolmentOrigin] = None,
                                submissionStatus: Option[SubmissionStatus] = None,
                                journeyStep: Option[JourneyStep] = None,
                                userDetails: Option[UserDetailsModel] = None,
                                failureCount: Option[Int] = None)