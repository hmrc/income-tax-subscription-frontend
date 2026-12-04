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

package controllers.individual.tasklist.addbusiness

import controllers.SignUpBaseController
import controllers.individual.actions.{IdentifierAction, SignUpJourneyRefiner}
import forms.common.DisplayNameForm
import play.api.mvc.*
import services.SubscriptionDetailsService
import uk.gov.hmrc.http.InternalServerException
import views.html.individual.tasklist.addbusiness.AddDisplayNames

import javax.inject.{Inject, Singleton}
import scala.concurrent.{ExecutionContext, Future}

@Singleton
class AddDisplayNamesController @Inject()(view: AddDisplayNames,
                                          identify: IdentifierAction,
                                          journeyRefiner: SignUpJourneyRefiner,
                                          subscriptionDetailsService: SubscriptionDetailsService)
                                         (implicit val ec: ExecutionContext,
                                                   mcc: MessagesControllerComponents) extends SignUpBaseController {


  def show(editMode: Boolean): Action[AnyContent] = (identify andThen journeyRefiner).async { implicit request =>
    subscriptionDetailsService.fetchAllSoleTraderBusinesses(request.reference) map { soleTraderBusinesses =>
      val duplicateBusinessName = soleTraderBusinesses.getBusinessesWithDuplicateNames.headOption.flatMap(_.name)
      Ok(view(
        displayNameForm = DisplayNameForm.displayNameForm.fill(soleTraderBusinesses.businesses.map(_.displayName.getOrElse(""))),
        postAction = controllers.individual.tasklist.addbusiness.routes.AddDisplayNamesController.submit(editMode),
        businesses = soleTraderBusinesses.businesses,
        duplicateBusinessName = duplicateBusinessName
      ))
    }
  }

  def submit(editMode: Boolean): Action[AnyContent] = (identify andThen journeyRefiner).async { implicit request =>
    subscriptionDetailsService.fetchAllSoleTraderBusinesses(request.reference).flatMap { soleTraderBusinesses =>
      val duplicateBusinessName = soleTraderBusinesses.getBusinessesWithDuplicateNames.headOption.flatMap(_.name)

      DisplayNameForm.validateDisplayNames(
        DisplayNameForm.displayNameForm.bindFromRequest(),
        soleTraderBusinesses.businesses.size
      ).fold(
        formWithErrors =>
          Future.successful(BadRequest(view(
            displayNameForm = formWithErrors,
            postAction = controllers.individual.tasklist.addbusiness.routes.AddDisplayNamesController.submit(editMode),
            businesses = soleTraderBusinesses.businesses,
            duplicateBusinessName = duplicateBusinessName
          ))),
        displayNames => {
          val businessesWithDisplayNames = soleTraderBusinesses.addDisplayNames(displayNames)
          subscriptionDetailsService.saveBusinesses(request.reference, businessesWithDisplayNames.businesses) map {
            case Right(_) if editMode => Redirect(controllers.individual.routes.GlobalCheckYourAnswersController.show)
            case Right(_) => Redirect(controllers.individual.sps.routes.SPSHandoffController.redirectToSPS)
            case Left(_) => throw new InternalServerException("[AddDisplayNamesController][submit] - failed to save business display names")
          }
        }
      )
    }
  }
}
