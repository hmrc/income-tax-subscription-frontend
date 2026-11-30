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

package forms.common

import forms.common.DisplayNameForm.{displayName, displayNameForm, populateNameData, validateDisplayNames}
import org.scalatestplus.play.PlaySpec
import play.api.data.FormError

class DisplayNameFormSpec extends PlaySpec {

  private val emptyError = "error.display-name.business-display-name.empty.individual"
  private val agentEmptyError = "error.display-name.business-display-name.empty.agent"
  private val maxLengthError = "error.display-name.business-display-name.max-length"
  private val invalidError = "error.display-name.business-display-name.invalid"
  private val minLengthError = "error.display-name.business-display-name.min-length"

  "displayNameForm" should {
    "bind and trim multiple valid business names" in {
      val boundForm = displayNameForm.bind(Map(
        s"$displayName[0]" -> "  First business  ",
        s"$displayName[1]" -> "Second business’s"
      ))

      boundForm.errors mustBe empty
      boundForm.value mustBe Some(Seq("First business", "Second business’s"))
    }

    "return an indexed error when an individual leaves a business name empty" in {
      val boundForm = validateDisplayNames(
        displayNameForm.bind(Map(s"$displayName[0]" -> "   ")),
        expectedCount = 1
      )

      boundForm.value mustBe None
      boundForm.errors mustBe Seq(FormError(s"$displayName[0]", emptyError, Seq(1)))
    }

    "return an indexed error when an agent leaves a business name empty" in {
      val boundForm = validateDisplayNames(
        displayNameForm.bind(Map(s"$displayName[1]" -> "   ")),
        expectedCount = 2,
        isAgent = true
      )

      boundForm.value mustBe None
      boundForm.errors mustBe Seq(FormError(s"$displayName[1]", agentEmptyError, Seq(2)))
    }

    "return an error when a display name exceeds the maximum length" in {
      val boundForm = displayNameForm.bind(Map(s"$displayName[0]" -> "a" * 36))

      boundForm.value mustBe None
      boundForm.errors mustBe Seq(FormError(s"$displayName[0]", maxLengthError))
    }

    "return an error when a business name contains a character outside the allowed set" in {
      val boundForm = displayNameForm.bind(Map(s"$displayName[0]" -> "Business@"))

      boundForm.value mustBe None
      boundForm.errors mustBe Seq(FormError(s"$displayName[0]", invalidError))
    }

    "accept the curly apostrophe and reject an unlisted straight apostrophe" in {
      displayNameForm.bind(Map(s"$displayName[0]" -> "Smith’s Business")).errors mustBe empty
      displayNameForm.bind(Map(s"$displayName[0]" -> "Smith's Business")).errors mustBe
        Seq(FormError(s"$displayName[0]", invalidError))
    }

    "return an error when a display name has fewer than two letters" in {
      val boundForm = displayNameForm.bind(Map(s"$displayName[0]" -> "123"))

      boundForm.value mustBe None
      boundForm.errors mustBe Seq(FormError(s"$displayName[0]", minLengthError))
    }

    "return errors for duplicate updated business names" in {
      val boundForm = displayNameForm.bind(Map(
        s"$displayName[0]" -> "Same business",
        s"$displayName[1]" -> "Same business"
      ))

      validateDisplayNames(boundForm, expectedCount = 2).errors.map(_.key) mustBe Seq(
        s"$displayName[0]",
        s"$displayName[1]"
      )
    }

    "return an error when the number of updated names does not match the number of businesses" in {
      val boundForm = displayNameForm.bind(Map(s"$displayName[0]" -> "Business"))

      validateDisplayNames(boundForm, expectedCount = 2).errors mustBe Seq(
        FormError(displayName, "error.display-name.count")
      )
    }

    "populate indexed form data from optional updated names" in {
      populateNameData(Seq(Some("First business"), None, Some("Third business"))) mustBe Map(
        s"$displayName[0]" -> "First business",
        s"$displayName[1]" -> "",
        s"$displayName[2]" -> "Third business"
      )
    }
  }
}
