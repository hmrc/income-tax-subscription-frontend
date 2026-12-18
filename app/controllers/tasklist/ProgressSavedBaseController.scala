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

package controllers.tasklist

import controllers.SignUpBaseController
import models.audits.SaveAndComebackAuditing.SaveAndComeBackAuditModel
import play.api.mvc.{MessagesControllerComponents, Request, Result}
import services.{AuditingService, SubscriptionDetailsService}
import uk.gov.hmrc.http.{HeaderCarrier, InternalServerException}
import utilities.{AccountingPeriodUtil, CacheExpiryDateProvider, CurrentDateProvider}

import scala.concurrent.{ExecutionContext, Future}

abstract class ProgressSavedBaseController(auditingService: AuditingService,
                                           cacheExpiryDateProvider: CacheExpiryDateProvider,
                                           currentDateProvider: CurrentDateProvider,
                                           subscriptionDetailsService: SubscriptionDetailsService)
                                          (implicit ec: ExecutionContext,
                                           mcc: MessagesControllerComponents) extends SignUpBaseController {

  protected def showProgressSaved(reference: String,
                                  location: Option[String],
                                  userType: String,
                                  utr: String,
                                  nino: String,
                                  maybeAgentReferenceNumber: Option[String],
                                  render: String => Result)
                                 (implicit request: Request[?],
                                  hc: HeaderCarrier): Future[Result] = {
    subscriptionDetailsService.fetchLastUpdatedTimestamp(reference).flatMap {
      case Some(timestamp) =>
        location match {
          case Some(saveAndRetrieveLocation) =>
            retrieveAuditData(
              reference,
              userType,
              utr,
              nino,
              maybeAgentReferenceNumber,
              saveAndRetrieveLocation
            ).flatMap { auditData =>
              auditingService.audit(auditData).map { _ =>
                render(cacheExpiryDateProvider.expiryDateOf(timestamp.dateTime))
              }
            }
          case None =>
            Future.successful(render(cacheExpiryDateProvider.expiryDateOf(timestamp.dateTime)))
        }
      case None =>
        throw new InternalServerException("[ProgressSavedController][show] - The last updated timestamp cannot be retrieved")
    }
  }

  private def retrieveAuditData(reference: String,
                                userType: String,
                                utr: String,
                                nino: String,
                                maybeAgentReferenceNumber: Option[String],
                                location: String)
                               (implicit hc: HeaderCarrier): Future[SaveAndComeBackAuditModel] = {
    for {
      businesses <- subscriptionDetailsService.fetchAllSelfEmployments(reference)
      property <- subscriptionDetailsService.fetchProperty(reference)
      overseasProperty <- subscriptionDetailsService.fetchOverseasProperty(reference)
      selectedTaxYear <- subscriptionDetailsService.fetchSelectedTaxYear(reference)
    } yield {
      SaveAndComeBackAuditModel(
        userType = userType,
        maybeAgentReferenceNumber = maybeAgentReferenceNumber,
        utr = utr,
        nino = nino,
        saveAndRetrieveLocation = location,
        currentTaxYear = AccountingPeriodUtil.getTaxEndYear(currentDateProvider.getCurrentDate),
        selectedTaxYear = selectedTaxYear,
        selfEmployments = businesses,
        maybePropertyModel = property,
        maybeOverseasPropertyModel = overseasProperty
      )
    }
  }
}
