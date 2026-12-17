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

package views.tasklist

import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import utilities.ViewSpec
import views.html.tasklist.ProgressSaved

class ProgressSavedViewSpec extends ViewSpec {

  private val progressSavedView = app.injector.instanceOf[ProgressSaved]
  private val expirationDate = "Monday, 20 October 2021"

  Seq(false, true).foreach { isAgent =>
    val expected = ExpectedContent(isAgent)

    s"Progress saved view (isAgent = $isAgent)" must {
      "have a title" in {
        document(isAgent).title mustBe expected.title
      }

      "have a summary in the first paragraph" in {
        document(isAgent).select("p.govuk-body").get(0).text mustBe expected.summary
      }

      "have a heading" in {
        document(isAgent).select("h1.govuk-heading-l").text mustBe expected.heading
      }

      "have a subheading" in {
        document(isAgent).select("h2.govuk-heading-m").get(0).text mustBe expected.subheading
      }

      if (isAgent) {
        "have a paragraph 1" in {
          document(isAgent).select("p.govuk-body").get(1).text mustBe expected.paragraph1
        }

        "have a bullet 1" in {
          document(isAgent).select(".govuk-list--bullet").select("li:nth-of-type(1)").text mustBe expected.bullet1
        }

        "have a bullet 2" in {
          document(isAgent).select(".govuk-list--bullet").select("li:nth-of-type(2)").text mustBe expected.bullet2
        }

        "have a paragraph 2" in {
          document(isAgent).select("p.govuk-body").get(2).text mustBe expected.paragraph2
        }

        "have a sign up link" which {
          "redirects to YourIncomeSources" in {
            document(isAgent).select("a.sign-up-link").attr("href") mustBe expected.signUpLink
          }
        }

        "have a sign out link" in {
          document(isAgent).select("a.sign-out-link").attr("href") mustBe expected.signOutLink
        }
      } else {
        "have a paragraph 2" in {
          document(isAgent).select("p.govuk-body").get(1).text mustBe expected.paragraph2
        }

        "have a paragraph 3" in {
          document(isAgent).select("p.govuk-body").get(2).text mustBe expected.paragraph3
        }

        "have a sign up link" in {
          document(isAgent).select("#sign-up-link").attr("href") mustBe expected.signUpLink
        }
      }
    }
  }

  private def document(isAgent: Boolean): Document =
    Jsoup.parse(progressSavedView(expirationDate, isAgent)(play.api.test.FakeRequest(), implicitly).body)

  private case class ExpectedContent(isAgent: Boolean) {
    val title: String =
      if (isAgent) "Progress saved - Sign up your clients for Making Tax Digital for Income Tax - GOV.UK"
      else "Progress saved - Sign up for Making Tax Digital for Income Tax - GOV.UK"

    val heading = "Progress saved"
    val subheading = "What you can do next"
    val summary: String =
      if (isAgent) s"We’ll save your client’s data until $expirationDate."
      else s"We’ll save your data until $expirationDate."
    val paragraph1 = "You can:"
    val bullet1 = "continue signing up this client"
    val bullet2 = "sign up another client"
    val paragraph2: String =
      if (isAgent) "If you sign out, you’ll need to sign in again using the user ID and password you use for your agent services account."
      else "If you sign out, you’ll need to sign in again using the user ID and password you use for your Self Assessment."
    val paragraph3 = "Or you can continue signing up."
    val signUpLink: String =
      if (isAgent) controllers.agent.tasklist.addbusiness.routes.YourIncomeSourceToSignUpController.show.url
      else controllers.individual.tasklist.addbusiness.routes.YourIncomeSourceToSignUpController.show.url
    val signOutLink: String = controllers.agent.routes.AddAnotherClientController.addAnother().url
  }
}
