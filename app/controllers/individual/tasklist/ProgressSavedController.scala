/*
 * Copyright 2023 HM Revenue & Customs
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

package controllers.individual.tasklist

import controllers.individual.actions.{IdentifierAction, SignUpJourneyRefiner}
import models.audits.SaveAndComebackAuditing
import controllers.tasklist.ProgressSavedBaseController
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import services.{AuditingService, SubscriptionDetailsService}
import utilities.{CacheExpiryDateProvider, CurrentDateProvider}
import views.html.tasklist.ProgressSaved

import javax.inject.{Inject, Singleton}
import scala.concurrent.ExecutionContext

@Singleton
class ProgressSavedController @Inject()(progressSavedView: ProgressSaved,
                                        currentDateProvider: CurrentDateProvider,
                                        cacheExpiryDateProvider: CacheExpiryDateProvider,
                                        subscriptionDetailsService: SubscriptionDetailsService)
                                       (auditingService: AuditingService,
                                        identify: IdentifierAction,
                                        refine: SignUpJourneyRefiner)
                                       (implicit ec: ExecutionContext,
                                        mcc: MessagesControllerComponents)
  extends ProgressSavedBaseController(auditingService, cacheExpiryDateProvider, currentDateProvider, subscriptionDetailsService) {

  def show(location: Option[String] = None): Action[AnyContent] = (identify andThen refine).async { implicit request =>
    showProgressSaved(
      reference = request.reference,
      location = location,
      userType = SaveAndComebackAuditing.individualUserType,
      utr = request.request.utr.getOrElse(""),
      nino = request.nino,
      maybeAgentReferenceNumber = None,
      render = expiryDate => Ok(progressSavedView(expiryDate, isAgent = false))
    )
  }
}
