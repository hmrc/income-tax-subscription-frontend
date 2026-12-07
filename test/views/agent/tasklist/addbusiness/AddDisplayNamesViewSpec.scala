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

package views.agent.tasklist.addbusiness

import forms.common.DisplayNameForm
import models.common.SoleTraderBusiness
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import play.twirl.api.HtmlFormat
import utilities.ViewSpec
import views.html.agent.tasklist.addbusiness.AddDisplayNames

class AddDisplayNamesViewSpec extends ViewSpec {

  private val addDisplayNames: AddDisplayNames = app.injector.instanceOf[AddDisplayNames]
  private val businesses = Seq(
    SoleTraderBusiness(id = "business-1", name = Some("Business one"), displayName = Some("Renamed business one"), trade = Some("Trade one")),
    SoleTraderBusiness(id = "business-2", name = Some("Business two"), trade = Some("Trade two")),
    SoleTraderBusiness(id = "business-3", name = Some("Business three"), displayName = Some("Renamed business three"), trade = Some("Trade three"))
  )
  private val page: HtmlFormat.Appendable = addDisplayNames(
    DisplayNameForm.displayNameForm.fill(businesses.map(_.displayName.getOrElse(""))),
    testCall,
    businesses,
    Some("Business one")
  )
  private val pageDocument: Document = Jsoup.parse(page.body)

  "AddDisplayNames" should {
    "use the agent template and display the page heading" in new TemplateViewTest(
      view = page,
      title = AgentDisplayNamesContent.title,
      isAgent = true
    ) {
      pageDocument.mainContent.getH1Element.text mustBe AgentDisplayNamesContent.heading
    }

    "display the duplicate business guidance and an updated name field for each business" in {
      val main = pageDocument.mainContent

      main.selectSeq("h2").map(_.text) mustBe Seq(
        AgentDisplayNamesContent.subHeading(1),
        AgentDisplayNamesContent.subHeading(2),
        AgentDisplayNamesContent.subHeading(3)
      )
      main.text must include(AgentDisplayNamesContent.question(1))
      main.text must include(AgentDisplayNamesContent.question(2))
      main.text must include(AgentDisplayNamesContent.question(3))

      main.text must include("As your client has more than one business called Business one")
      main.text must include("We recommend you add something to each of your client’s business names.")
      main.text must include("This only affects how your client’s businesses are identified across HMRC services and in the software.")
      main.text must include("Only include uppercase or lowercase letters, full stops, commas, digits, and special characters &, ’, /, \\, -.")
      main.selectHead(".govuk-inset-text").text mustBe AgentDisplayNamesContent.inset
      main.text must include("Business one")
      main.text must include("Trade one")
      main.text must include("Business two")
      main.text must include("Trade two")
      main.text must include("Business three")
      main.text must include("Trade three")
      main.selectSeq("input").map(_.attr("name")) must contain theSameElementsAs Seq(
        "business-display-name[0]",
        "business-display-name[1]",
        "business-display-name[2]"
      )
      main.selectSeq("input").map(_.attr("value")) mustBe Seq(
        "Renamed business one",
        "",
        "Renamed business three"
      )
      main.selectHead("form").attr("action") mustBe testCall.url
      main.selectHead("button[type=submit]").text mustBe AgentDisplayNamesContent.confirmAndContinue
    }
  }

  private object AgentDisplayNamesContent {
    val title = "Review the business names for your client’s income sources"
    val heading = "Review the business names for your client’s income sources"
    val confirmAndContinue = "Confirm and continue"
    val inset = "Your client will not need to change the business name anywhere else (such as when dealing with customers or banks)."
    def subHeading(index: Int): String = s"Sole trader business $index"
    def question(index: Int): String = s"What business name do you want to give to sole trader business $index?"
  }
}
