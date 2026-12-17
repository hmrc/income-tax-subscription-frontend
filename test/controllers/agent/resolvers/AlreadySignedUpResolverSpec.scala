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

package controllers.agent.resolvers

import common.Constants.hmrcAsAgent
import controllers.ControllerSpec
import models.*
import models.requests.agent.IdentifierRequest
import models.status.GetITSAStatus.*
import models.status.GetITSAStatusModel
import org.apache.pekko.util.Timeout
import org.mockito.ArgumentMatchers
import org.mockito.Mockito.{reset, times, verify, when}
import org.scalatest.BeforeAndAfterEach
import play.api.http.Status.SEE_OTHER
import play.api.mvc.AnyContent
import play.api.test.FakeRequest
import play.api.test.Helpers.{redirectLocation, session, status}
import services.GetITSAStatusService
import uk.gov.hmrc.http.HeaderCarrier

import java.util.concurrent.TimeUnit
import scala.concurrent.Future

class AlreadySignedUpResolverSpec extends ControllerSpec
  with BeforeAndAfterEach {

  private val mockGetITSAStatusService = mock[GetITSAStatusService]

  private val resolver = new AlreadySignedUpResolver(
    mockGetITSAStatusService
  )(ec)

  private val sessionData = SessionData()
  private implicit val hc: HeaderCarrier = HeaderCarrier()
  private implicit val timeout: Timeout = Timeout(5, TimeUnit.SECONDS)

  private val baseRequest: FakeRequest[AnyContent] = FakeRequest()
  private implicit val request: IdentifierRequest[AnyContent] =
    IdentifierRequest(baseRequest, arn = "test-arn", sessionData = sessionData)

  private val notOptedOut = Seq(
    NoStatus,
    MTDMandated,
    MTDVoluntary,
    Dormant
  )

  override def beforeEach(): Unit = {
    super.beforeEach()
    reset(mockGetITSAStatusService)
  }

  "resolve" should {
    "redirect to Already signed up exempt when the client is exempt, regardless of channel" in {
      val channels = Seq[Option[Channel]](Some(CustomerLed), Some(HmrcLedConfirmed), Some(HmrcLedUnconfirmed), None)
      channels.foreach { channel =>
        Seq(DigitallyExempt, MTDExempt).foreach { itsaStatus =>
          reset(mockGetITSAStatusService)

          when(mockGetITSAStatusService.getITSAStatus(
            ArgumentMatchers.eq(sessionData)
          )(ArgumentMatchers.any())).thenReturn(
            Future.successful(Some(GetITSAStatusModel(itsaStatus)))
          )

          val result = resolver.resolve(sessionData, channel)

          status(result) mustBe SEE_OTHER
          redirectLocation(result) mustBe Some(controllers.agent.handoffs.routes.AlreadySignedUpExemptController.show.url)
          session(result).get(hmrcAsAgent) mustBe Some("true")

          verify(mockGetITSAStatusService, times(1)).getITSAStatus(
            ArgumentMatchers.eq(sessionData)
          )(ArgumentMatchers.any())
        }
      }
    }

    "redirect to Client already signed up (HOA06C) when client is not opted out and OptBackIn feature switch is enabled" in {
      val channels = Seq[Option[Channel]](Some(CustomerLed), Some(HmrcLedConfirmed), None)
      channels.foreach { channel =>
        notOptedOut.foreach { itsaStatus =>
          reset(mockGetITSAStatusService)

          when(mockGetITSAStatusService.getITSAStatus(
            ArgumentMatchers.eq(sessionData)
          )(ArgumentMatchers.any())).thenReturn(
            Future.successful(Some(GetITSAStatusModel(itsaStatus)))
          )

          val result = resolver.resolve(sessionData, channel)

          status(result) mustBe SEE_OTHER
          redirectLocation(result) mustBe Some(controllers.agent.matching.routes.ClientAlreadySubscribedController.show.url)
          session(result).get(hmrcAsAgent) mustBe Some("true")

          verify(mockGetITSAStatusService, times(1)).getITSAStatus(
            ArgumentMatchers.eq(sessionData)
          )(ArgumentMatchers.any())
        }
      }
    }

    "redirect to Client already signed up (HOA06C) when client has no status and OptBackIn feature switch is enabled" in {
      when(mockGetITSAStatusService.getITSAStatus(
        ArgumentMatchers.eq(sessionData)
      )(ArgumentMatchers.any())).thenReturn(
        Future.successful(None)
      )

      val result = resolver.resolve(sessionData, None)

      status(result) mustBe SEE_OTHER
      redirectLocation(result) mustBe Some(controllers.agent.matching.routes.ClientAlreadySubscribedController.show.url)
      session(result).get(hmrcAsAgent) mustBe Some("true")

      verify(mockGetITSAStatusService, times(1)).getITSAStatus(
        ArgumentMatchers.eq(sessionData)
      )(ArgumentMatchers.any())
    }

    "redirect to Check client income sources (HOA06A) when channel is unconfirmed and the client is not exempt" in {
      val itsaStatuses = notOptedOut.map(Some(_)) ++ Seq(Some(Annual), None)
      itsaStatuses.foreach { itsaStatus =>
        reset(mockGetITSAStatusService)

        when(mockGetITSAStatusService.getITSAStatus(
          ArgumentMatchers.eq(sessionData)
        )(ArgumentMatchers.any())).thenReturn(
          Future.successful(itsaStatus.map(GetITSAStatusModel(_)))
        )

        val result = resolver.resolve(sessionData, Some(HmrcLedUnconfirmed))

        status(result) mustBe SEE_OTHER
        redirectLocation(result) mustBe Some(
          controllers.agent.handoffs.routes.CheckClientIncomeSourcesController.show.url
        )
        session(result).get(hmrcAsAgent) mustBe Some("true")

        verify(mockGetITSAStatusService, times(1)).getITSAStatus(
          ArgumentMatchers.eq(sessionData)
        )(ArgumentMatchers.any())
      }
    }

    "Go to Client opted out (HOA06B) when not triggered migration and ITSA status is Annual" in {
      val channels = Seq[Option[Channel]](Some(CustomerLed), Some(HmrcLedConfirmed), None)
      channels.foreach { channel =>
        reset(mockGetITSAStatusService)

        when(mockGetITSAStatusService.getITSAStatus(
          ArgumentMatchers.eq(sessionData)
        )(ArgumentMatchers.any())).thenReturn(
          Future.successful(Some(GetITSAStatusModel(Annual)))
        )

        val result = resolver.resolve(sessionData, channel)

        status(result) mustBe SEE_OTHER
        redirectLocation(result) mustBe Some(controllers.agent.handoffs.routes.OptedOutController.show.url)
      }
    }
  }
}
