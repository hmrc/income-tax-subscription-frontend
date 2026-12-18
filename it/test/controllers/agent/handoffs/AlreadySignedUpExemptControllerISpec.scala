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

package controllers.agent.handoffs

import helpers.IntegrationTestConstants.basGatewaySignIn
import helpers.agent.ComponentSpecBase
import helpers.agent.servicemocks.AuthStub
import org.jsoup.Jsoup
import play.api.http.Status.{OK, SEE_OTHER}

class AlreadySignedUpExemptControllerISpec extends ComponentSpecBase {

  private val path = "/hand-offs/already-signed-up-exempt"

  s"GET ${routes.AlreadySignedUpExemptController.show.url}" must {
    "display the exempt handoff page with a continue form" in {
      AuthStub.stubAuthSuccess()

      val result = IncomeTaxSubscriptionFrontend.get(path)

      result must have(
        httpStatus(OK),
        pageTitle(messages("agent.already-signed-up-exempt.heading") + agentTitleSuffix)
      )

      val document = Jsoup.parse(result.body)
      document.select("h1").text mustBe messages("agent.already-signed-up-exempt.heading")
      val form = document.select("main form")
      form.attr("method") mustBe "POST"
      form.attr("action") mustBe routes.AlreadySignedUpExemptController.submit.url
      form.select("button").text mustBe "Continue"
    }

    "redirect unauthenticated users to the login page" in {
      AuthStub.stubUnauthorised()

      val result = IncomeTaxSubscriptionFrontend.get(path)

      result must have(
        httpStatus(SEE_OTHER),
        redirectURI(basGatewaySignIn(s"/client$path"))
      )
    }
  }

  s"POST ${routes.AlreadySignedUpExemptController.submit.url}" must {
    "redirect to the Agent Services Account home page" in {
      AuthStub.stubAuthSuccess()

      val result = IncomeTaxSubscriptionFrontend.post(path)(Map.empty)

      result must have(
        httpStatus(SEE_OTHER),
        redirectURI(appConfig.agentServicesAccountHomeUrl)
      )
    }

    "redirect unauthenticated users to the login page" in {
      AuthStub.stubUnauthorised()

      val result = IncomeTaxSubscriptionFrontend.post(path)(Map.empty)

      result must have(
        httpStatus(SEE_OTHER),
        redirectURI(basGatewaySignIn(s"/client$path"))
      )
    }
  }
}
