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

package controllers.individual

import config.AppConfig
import controllers.SessionTimeoutBaseController
import play.api.mvc.*
import views.html.timeout.Timeout

import javax.inject.{Inject, Singleton}

@Singleton
class SessionTimeoutController @Inject()(timeoutView: Timeout, mcc: MessagesControllerComponents, appConfig: AppConfig)
  extends SessionTimeoutBaseController(
    timeoutView,
    mcc,
    appConfig,
    isAgent = false,
    controllers.individual.matching.routes.HomeController.index.url
  )
