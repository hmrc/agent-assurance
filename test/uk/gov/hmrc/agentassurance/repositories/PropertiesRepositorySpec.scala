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

package uk.gov.hmrc.agentassurance.repositories

import scala.concurrent.ExecutionContext.Implicits.global

import org.scalatestplus.play.PlaySpec
import play.api.test.Helpers.*
import uk.gov.hmrc.agentassurance.models.Property
import uk.gov.hmrc.mongo.test.CleanMongoCollectionSupport

class PropertiesRepositorySpec
extends PlaySpec
with CleanMongoCollectionSupport:

  val repository = new PropertiesRepositoryImpl(mongoComponent)

  "PropertiesRepository.deletePropertiesByKey" should:
    "delete every property with the matching key" in:
      await(repository.upsertProperty(Property("manually-assured", "1234567890")))
      await(repository.upsertProperty(Property("manually-assured", "0987654321")))
      await(repository.upsertProperty(Property("refusal-to-deal-with", "1234567890")))

      await(repository.deletePropertiesByKey("manually-assured")).mustBe(2)

      await(repository.propertyExists(Property("manually-assured", "1234567890"))).mustBe(false)
      await(repository.propertyExists(Property("manually-assured", "0987654321"))).mustBe(false)
      await(repository.propertyExists(Property("refusal-to-deal-with", "1234567890"))).mustBe(true)

    "return zero when no properties have the matching key" in:
      await(repository.deletePropertiesByKey("manually-assured")).mustBe(0)

end PropertiesRepositorySpec
