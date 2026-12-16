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

package views.individual.handoffs

import org.jsoup.Jsoup
import utilities.ViewSpec
import views.html.individual.handoffs.AlreadySignedUpExempt

class AlreadySignedUpExemptViewSpec extends ViewSpec {
  private val view = app.injector.instanceOf[AlreadySignedUpExempt]
  private val postAction = controllers.individual.handoffs.routes.AlreadySignedUpExemptController.submit
  private val heading = "You’re exempt from Making Tax Digital for Income Tax"
  private val contactUrl = "https://www.gov.uk/find-hmrc-contacts/self-assessment-general-enquiries"

  "AlreadySignedUpExempt" when {
    "User is MTD Enrolled" must {
      lazy val page = view(true, postAction)
      lazy val document = Jsoup.parse(page.body)
      "have the correct template details" in new TemplateViewTest(view = page, title = heading)

      "have a page heading" in {
        document.mainContent.selectHead("h1").text mustBe heading
      }

      "have the exemption paragraph" in {
        document.mainContent.selectNth("p", 1).text mustBe
          "This means you do not have to use it unless your circumstances change."
      }

      "have a next steps heading" in {
        document.mainContent.selectHead("h2").text mustBe "Next steps"
      }

      "have the first next steps paragraph" in {
        document.mainContent.selectNth("p", 2).text mustBe
          "If your circumstances change, you must let HMRC know (opens in new tab)."
      }

      "have an HMRC contact link in the first next steps paragraph" in {
        document.mainContent.selectNth("p", 2).selectHead("a").mustHaveNewTabLink(
          text = "you must let HMRC know",
          href = contactUrl
        )
      }

      "have the second next steps paragraph" in {
        document.mainContent.selectNth("p", 3).text mustBe
          "You can manage your Self Assessment details and other services by signing into your HMRC online services account."
      }

      "have a continue form" which {
        "submits to the correct action" in {
          val form = document.mainContent.selectHead("form")
          form.attr("method") mustBe "POST"
          form.attr("action") mustBe postAction.url
        }

        "has the correct text" in {
          val button = document.mainContent.selectHead("form").selectHead("button.govuk-button")
          button.text mustBe "Continue"
          button.attr("type") mustBe "submit"
        }
      }
    }
    "User is not MTD Enrolled" must {
      lazy val page = view(false, postAction)
      lazy val document = Jsoup.parse(page.body)
      "have the correct template details" in new TemplateViewTest(view = page, title = heading)

      "have the third next steps paragraph" in {
        document.mainContent.selectNth("p", 4).text mustBe
          "You’ll need to sign in again using the same sign in details that you use for your Self Assessment tax return."
      }
    }
  }
}
