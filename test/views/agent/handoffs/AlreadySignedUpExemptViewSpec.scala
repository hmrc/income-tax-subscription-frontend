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

package views.agent.handoffs

import org.jsoup.Jsoup
import utilities.ViewSpec
import views.html.agent.handoffs.AlreadySignedUpExempt

class AlreadySignedUpExemptViewSpec extends ViewSpec {
  private val view = app.injector.instanceOf[AlreadySignedUpExempt]
  private val postAction = controllers.agent.handoffs.routes.AlreadySignedUpExemptController.submit
  private val heading = "Your client is exempt from Making Tax Digital for Income Tax"
  private lazy val page = view(postAction)
  private lazy val document = Jsoup.parse(page.body)

  "AlreadySignedUpExempt" must {
    "have the correct agent template details" in new TemplateViewTest(
      view = page,
      title = heading,
      isAgent = true
    )

    "have a page heading" in {
      document.mainContent.selectHead("h1").text mustBe heading
    }

    "have the exemption paragraph" in {
      document.mainContent.selectNth("p", 1).text mustBe
        "This means you do not have to use it unless your client\u2019s circumstances change."
    }

    "have the change of circumstances paragraph" in {
      document.mainContent.selectNth("p", 2).text mustBe
        "If your client\u2019s circumstances change, you or your client must let HMRC know (opens in new tab)."
    }

    "have an HMRC contact link that opens in a new tab" in {
      document.mainContent.selectNth("p", 2).selectHead("a").mustHaveNewTabLink(
        text = "you or your client must let HMRC know",
        href = "https://www.gov.uk/find-hmrc-contacts/self-assessment-general-enquiries"
      )
    }

    "have a continue form" which {
      "submits to the correct action" in {
        val form = document.mainContent.selectHead("form")
        form.attr("method") mustBe "POST"
        form.attr("action") mustBe postAction.url
      }

      "has a continue button" in {
        val button = document.mainContent.selectHead("form").selectHead("button.govuk-button")
        button.text mustBe "Continue"
        button.attr("type") mustBe "submit"
      }
    }
  }
}
