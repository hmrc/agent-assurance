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

package uk.gov.hmrc.agentassurance.services

import play.api.Logger
import uk.gov.hmrc.agentassurance.repositories.PropertiesRepository
import javax.inject.Inject
import javax.inject.Singleton
import scala.concurrent.ExecutionContext
import scala.concurrent.Future
import uk.gov.hmrc.mongo.lock.LockService
import uk.gov.hmrc.mongo.lock.MongoLockRepository

import scala.concurrent.duration.DurationInt

@Singleton
class DeleteManuallyAssuredJob @Inject() (
  propertiesRepository: PropertiesRepository,
  mongoLockRepository: MongoLockRepository
)(implicit ec: ExecutionContext) {

  private val logger = Logger(getClass)
  private val lockService = LockService(
    mongoLockRepository,
    "delete-manually-assured-job-lock",
    15.minute
  )

  val startupResult: Future[Unit] = deleteManuallyAssuredOnStartUp()

  def deleteManuallyAssuredOnStartUp(): Future[Unit] =
    lockService
      .withLock {
        logger.info("Starting deletion of manually-assured records")

        propertiesRepository
          .deletePropertiesByKey("manually-assured")
          .map { deletedCount =>
            logger.info(
              s"Deleted $deletedCount manually-assured records"
            )
          }
          .recover { case e: Throwable => logger.error("Failed to delete manually-assured records", e) }
      }.map(_ => ())

}
