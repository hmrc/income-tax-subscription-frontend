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

package controllers.agent.tasklist

import config.AppConfig
import controllers.agent.actions.{ConfirmedClientJourneyRefiner, IdentifierAction}
import models.audits.SaveAndComebackAuditing
import controllers.tasklist.ProgressSavedBaseController
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import services.{AuditingService, SubscriptionDetailsService}
import utilities.{CacheExpiryDateProvider, CurrentDateProvider}
import views.html.tasklist.ProgressSaved

import javax.inject.{Inject, Singleton}
import scala.concurrent.ExecutionContext

@Singleton
class ProgressSavedController @Inject()(identify: IdentifierAction,
                                        journeyRefiner: ConfirmedClientJourneyRefiner,
                                        auditingService: AuditingService,
                                        cacheExpiryDateProvider: CacheExpiryDateProvider,
                                        currentDateProvider: CurrentDateProvider,
                                        subscriptionDetailsService: SubscriptionDetailsService,
                                        view: ProgressSaved,
                                        val appConfig: AppConfig)
                                       (implicit mcc: MessagesControllerComponents, ec: ExecutionContext)
  extends ProgressSavedBaseController(auditingService, cacheExpiryDateProvider, currentDateProvider, subscriptionDetailsService) {

  def show(location: Option[String] = None): Action[AnyContent] = (identify andThen journeyRefiner).async { implicit request =>
    showProgressSaved(
      reference = request.reference,
      location = location,
      userType = SaveAndComebackAuditing.agentUserType,
      utr = request.utr,
      nino = request.clientDetails.nino,
      maybeAgentReferenceNumber = Some(request.arn),
      render = expiryDate => Ok(view(expiryDate, isAgent = true))
    )
  }
}