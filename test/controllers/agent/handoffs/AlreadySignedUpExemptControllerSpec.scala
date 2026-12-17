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

import controllers.agent.AgentControllerBaseSpec
import controllers.agent.actions.mocks.MockIdentifierAction
import org.jsoup.Jsoup
import play.api.http.Status.{OK, SEE_OTHER}
import play.api.mvc.{Action, AnyContent}
import play.api.test.Helpers.*
import views.html.agent.handoffs.AlreadySignedUpExempt

class AlreadySignedUpExemptControllerSpec extends AgentControllerBaseSpec with MockIdentifierAction {

  override val controllerName: String = "AlreadySignedUpExemptController"
  override val authorisedRoutes: Map[String, Action[AnyContent]] = Map()

  private lazy val controller = new AlreadySignedUpExemptController(
    fakeIdentifierAction,
    app.injector.instanceOf[AlreadySignedUpExempt],
    appConfig
  )

  "show" should {
    "return the already signed up exempt page" in {
      val result = controller.show(fakeRequest)

      status(result) mustBe OK
      contentType(result) mustBe Some("text/html")
      charset(result) mustBe Some("utf-8")

      val document = Jsoup.parse(contentAsString(result))
      document.select("h1").text mustBe "Your client is exempt from Making Tax Digital for Income Tax"
      document.select("main form").attr("action") mustBe routes.AlreadySignedUpExemptController.submit.url
    }
  }

  "submit" should {
    "redirect to the Agent Services Account home page" in {
      val result = controller.submit(subscriptionRequest)

      status(result) mustBe SEE_OTHER
      redirectLocation(result) mustBe Some(appConfig.agentServicesAccountHomeUrl)
    }
  }
}
