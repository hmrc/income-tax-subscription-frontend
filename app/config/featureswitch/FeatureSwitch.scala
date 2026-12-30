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

package config.featureswitch

sealed trait FeatureSwitch {
  val name: String
  val displayText: String
}

sealed trait DatedFeatureSwitch extends FeatureSwitch

object FeatureSwitch {
  private val prefix = "feature-switch"

  val switches: Set[FeatureSwitch] = Set(
    ThrottlingFeature,
    AgentRelationshipSingleCall,
    TaxYear27To28Plus,
    SetupVAndCSessionData,
    CompositeEnrolmentKey,
    DistributedKnownFactsPattern,
    SubmissionAuditUpdate,
    DisplayName,
    NewClaimEnrolmentContent
  )

  def apply(str: String): FeatureSwitch =
    switches find (_.name == str) match {
      case Some(switch) => switch
      case None => throw new IllegalArgumentException("Invalid feature switch: " + str)
    }

  def get(str: String): Option[FeatureSwitch] = switches find (_.name == str)

  case object ThrottlingFeature extends FeatureSwitch {
    override val name = s"$prefix.throttle"
    override val displayText = "Throttle"
  }

  case object AgentRelationshipSingleCall extends FeatureSwitch {
    override val name: String = s"$prefix.agent-relationship-as-single-call"
    override val displayText: String = "Use single call for agent client relationship check"
  }

  case object TaxYear27To28Plus extends DatedFeatureSwitch {
    override val name: String = s"$prefix.tax-year-27-28-plus"
    override val displayText: String = "Tax year is 27/28 or later"
  }

  case object SetupVAndCSessionData extends FeatureSwitch {
    override val name: String = s"$prefix.setup-v-and-c-session-data"
    override val displayText: String = "Setup agent V&C session data"
  }

  case object CompositeEnrolmentKey extends FeatureSwitch {
    override val name: String = s"$prefix.composite-enrolment-key"
    override val displayText: String = "CompositeEnrolmentKey"
  }

  case object DistributedKnownFactsPattern extends FeatureSwitch {
    override val name: String = s"$prefix.distributed-known-facts-pattern"
    override val displayText: String = "DistributedKnownFactsPattern"
  }

  case object SubmissionAuditUpdate extends FeatureSwitch {
    override val name: String = s"$prefix.submission-audit-update"
    override val displayText: String = "Update submission audits"
  }

  case object DisplayName  extends FeatureSwitch {
    override val name: String = s"$prefix.display-name"
    override val displayText: String = "DisplayName"
  }

  case object NewClaimEnrolmentContent extends FeatureSwitch {
    override val name: String = s"$prefix.new-claim-enrolment-content"
    override val displayText: String = "NewClaimEnrolmentContent"
  }
}
