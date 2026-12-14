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

package uk.gov.hmrc.agentassurance.repositories

import com.google.inject.ImplementedBy
import org.apache.pekko.Done
import org.mongodb.scala.model.Aggregates.filter
import org.mongodb.scala.model.Aggregates.limit
import org.mongodb.scala.model.Aggregates.skip
import org.mongodb.scala.model.Filters.and
import org.mongodb.scala.model.Filters.equal
import org.mongodb.scala.model.Indexes.ascending
import org.mongodb.scala.model.IndexModel
import org.mongodb.scala.model.ReplaceOptions
import play.api.Logging
import uk.gov.hmrc.agentassurance.models.Property
import uk.gov.hmrc.mongo.MongoComponent
import uk.gov.hmrc.mongo.play.json.PlayMongoRepository

import javax.inject.Inject
import javax.inject.Singleton
import scala.concurrent.ExecutionContext
import scala.concurrent.Future

@ImplementedBy(classOf[PropertiesRepositoryImpl])
trait PropertiesRepository:

  def findProperties(
    key: String,
    page: Int,
    pageSize: Int
  ): Future[(Int, Seq[String])]

  def propertyExists(property: Property): Future[Boolean]

  def upsertProperty(property: Property): Future[Unit]

  def deleteProperty(property: Property): Future[Unit]

end PropertiesRepository

@Singleton
class PropertiesRepositoryImpl @Inject() (mongo: MongoComponent)(implicit ec: ExecutionContext)
extends PlayMongoRepository[Property](
  mongoComponent = mongo,
  collectionName = "agent-assurance",
  domainFormat = Property.propertyFormat,
  indexes = Seq(
    IndexModel(ascending("key"))
  )
)
with PropertiesRepository
with Logging:

  override lazy val requiresTtlIndex: Boolean = false

  override def findProperties(
    key: String,
    page: Int,
    pageSize: Int
  ): Future[(Int, Seq[String])] =

    val skipDuePageNumber = pageSize * (page - 1)

    val collectionSize = collection.find(equal("key", key)).toFuture().map(_.size)
    // TODO improve this query e.g. by using a facet to get total before a projection, skip & limit.
    val utrsForPage = collection
      .aggregate(
        Seq(
          filter(equal("key", key)),
          skip(skipDuePageNumber),
          limit(pageSize)
        )
      )
      .toFuture()
      .map(_.map(_.value))

    for
      size <- collectionSize
      utrs <- utrsForPage
    yield (size, utrs)
    end for
  end findProperties

  override def propertyExists(property: Property): Future[Boolean] =
    collection
      .find(and(equal("key", property.key), equal("value", property.value)))
      .first()
      .toFutureOption()
      .map(_.isDefined)

  override def upsertProperty(property: Property): Future[Unit] =
    collection
      .replaceOne(
        filter = and(equal("key", property.key), equal("value", property.value)),
        replacement = property,
        ReplaceOptions().upsert(true)
      )
      .toFuture()
      .map(_ => ())

  override def deleteProperty(property: Property): Future[Unit] =
    collection
      .deleteOne(and(equal("key", property.key), equal("value", property.value)))
      .toFuture()
      .map(_ => ())

  private def extractMaaListFromRepository: Future[Done] =
    collection
      .find(equal("key", "manually-assured"))
      .toFuture()
      .map(_.map(_.value))
      .map: maaList =>
        logger.warn(s"Extract: ${maaList.mkString(",")}")
        Done

  extractMaaListFromRepository

end PropertiesRepositoryImpl
