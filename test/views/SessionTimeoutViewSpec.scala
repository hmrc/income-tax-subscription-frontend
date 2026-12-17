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

package views

import messagelookup.individual.MessageLookup
import messagelookup.individual.MessageLookup.Timeout as messages
import play.api.test.FakeRequest
import utilities.ViewSpec
import views.html.timeout.Timeout

class SessionTimeoutViewSpec extends ViewSpec {

  private val timeoutView = app.injector.instanceOf[Timeout]

  private def page(isAgent: Boolean) = timeoutView(isAgent)(FakeRequest(), implicitly)

  private val userTypes = Seq(
    ("individual", false, controllers.individual.matching.routes.HomeController.index.url),
    ("agent", true, controllers.agent.matching.routes.HomeController.index.url)
  )

  userTypes.foreach { case (userTypeString, isAgent, homeUrl) =>
    s"The $userTypeString session timeout view" should {
      val testPage = TestView(
        name = "Session timeout view",
        title = messages.title,
        heading = messages.heading,
        page = page(isAgent),
        isAgent = isAgent,
        showSignOutInBanner = false
      )

      testPage.mustHavePara(messages.paragraph)
      testPage.mustHaveSignInButton(MessageLookup.Base.signIn, homeUrl)
    }
  }

}
