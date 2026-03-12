package crud

import org.mongodb.scala._
import org.mongodb.scala.model.Filters._
import org.mongodb.scala.model.Updates._
import org.mongodb.scala.model.{FindOneAndUpdateOptions, ReturnDocument}
import org.bson.Document

import scala.concurrent.Await
import scala.concurrent.duration._

object UserRepository {

  private val client: MongoClient = MongoClient("mongodb://localhost:27017")
  private val col: MongoCollection[Document] =
    client.getDatabase("testDB").getCollection("users")

  private val timeout: Duration = 10.seconds

  // ── Converters ──────────────────────────────────────────────────────────

  private def toDoc(u: User): Document =
    new Document()
      .append("_id", u.id)
      .append("name", u.name)
      .append("email", u.email)
      .append("age", u.age)

  private def fromDoc(d: Document): User =
    User(
      id = d.getString("_id"),
      name = d.getString("name"),
      email = d.getString("email"),
      age = d.getInteger("age")
    )

  // ── CREATE ───────────────────────────────────────────────────────────────

  def create(user: User): Either[String, User] =
    try {
      Await.result(col.insertOne(toDoc(user)).head(), timeout)
      Right(user)
    } catch {
      case e: Exception => Left(e.getMessage)
    }

  // ── READ one ─────────────────────────────────────────────────────────────

  def findById(id: String): Option[User] =
    Await
      .result(col.find(equal("_id", id)).headOption(), timeout)
      .map(fromDoc)

  // ── READ all ─────────────────────────────────────────────────────────────

  def findAll(): List[User] =
    Await
      .result(col.find().toFuture(), timeout)
      .map(fromDoc)
      .toList

  // ── UPDATE ───────────────────────────────────────────────────────────────

  def update(
      id: String,
      name: String,
      email: String,
      age: Int
  ): Option[User] = {
    val ops = combine(set("name", name), set("email", email), set("age", age))
    val options = FindOneAndUpdateOptions().returnDocument(ReturnDocument.AFTER)
    Await
      .result(
        col.findOneAndUpdate(equal("_id", id), ops, options).headOption(),
        timeout
      )
      .map(fromDoc)
  }

  // ── DELETE ───────────────────────────────────────────────────────────────

  def delete(id: String): Boolean =
    Await
      .result(col.deleteOne(equal("_id", id)).head(), timeout)
      .getDeletedCount > 0

  def close(): Unit = client.close()
}
