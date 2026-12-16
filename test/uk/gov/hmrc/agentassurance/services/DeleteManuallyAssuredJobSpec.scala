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

import scala.concurrent.ExecutionContext.Implicits.global
import scala.concurrent.Future

import org.scalamock.scalatest.MockFactory
import org.scalatestplus.play.PlaySpec
import play.api.test.Helpers.*
import uk.gov.hmrc.agentassurance.mocks.MockPropertiesRepository
import uk.gov.hmrc.mongo.CurrentTimestampSupport
import uk.gov.hmrc.mongo.lock.MongoLockRepository
import uk.gov.hmrc.mongo.test.CleanMongoCollectionSupport

class DeleteManuallyAssuredJobSpec
extends PlaySpec
with CleanMongoCollectionSupport
with MockFactory
with MockPropertiesRepository:

  val mongoLockRepository =
    new MongoLockRepository(mongoComponent, new CurrentTimestampSupport)

  "DeleteManuallyAssuredJob" should:
    "delete manually-assured properties when it starts" in:
      mockDeletePropertiesByKey("manually-assured")(Future.successful(3))

      val job =
        new DeleteManuallyAssuredJob(mockPropertiesRepository, mongoLockRepository)

      await(job.startupResult).mustBe(())

    "complete successfully when deletion fails" in:
      mockDeletePropertiesByKey("manually-assured")(
        Future.failed(new RuntimeException("delete failed"))
      )

      val job =
        new DeleteManuallyAssuredJob(mockPropertiesRepository, mongoLockRepository)

      await(job.startupResult).mustBe(())

end DeleteManuallyAssuredJobSpec
