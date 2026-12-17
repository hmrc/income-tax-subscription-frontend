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

package controllers.individual.handoffs

import helpers.ComponentSpecBase
import helpers.IntegrationTestConstants.{basGatewaySignIn, basGatewaySignOut}
import helpers.servicemocks.AuthStub
import play.api.http.Status.{OK, SEE_OTHER}

class AlreadySignedUpExemptControllerISpec extends ComponentSpecBase {

  s"GET ${routes.AlreadySignedUpExemptController.show.url}" must {
    "redirect to login when the user is not authorised" in {
      AuthStub.stubUnauthorised()

      val result = IncomeTaxSubscriptionFrontend.getAlreadySignedUpExempt

      result must have(
        httpStatus(SEE_OTHER),
        redirectURI(basGatewaySignIn())
      )
    }

    "display the exempt handoff page" in {
      AuthStub.stubEnrolled()

      val result = IncomeTaxSubscriptionFrontend.getAlreadySignedUpExempt

      result must have(
        httpStatus(OK),
        pageTitle(messages("individual.already-signed-up-exempt.heading") + " - Sign up for Making Tax Digital for Income Tax - GOV.UK")
      )
    }
  }

  s"POST ${routes.AlreadySignedUpExemptController.submit.url}" must {
    "redirect to login when the user is not authorised" in {
      AuthStub.stubUnauthorised()

      val result = IncomeTaxSubscriptionFrontend.postAlreadySignedUpExempt

      result must have(
        httpStatus(SEE_OTHER),
        redirectURI(basGatewaySignIn())
      )
    }

    "redirect to the view and change service when the user has an MTD enrolment" in {
      AuthStub.stubEnrolled()

      val result = IncomeTaxSubscriptionFrontend.postAlreadySignedUpExempt

      result must have(
        httpStatus(SEE_OTHER),
        redirectURI(appConfig.getVAndCUrl)
      )
    }

    "redirect to the tax account after signing out when the user has no MTD enrolment" in {
      AuthStub.stubEnrolled(withMtdEnrolment = false)

      val result = IncomeTaxSubscriptionFrontend.postAlreadySignedUpExempt

      result must have(
        httpStatus(SEE_OTHER),
        redirectURI(basGatewaySignOut("http://localhost:9280/account"))
      )
    }
  }
}
