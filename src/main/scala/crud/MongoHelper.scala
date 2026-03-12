package crud

import org.mongodb.scala._
import org.mongodb.scala.model.Filters._
import org.mongodb.scala.model.Updates._
import org.mongodb.scala.model.{FindOneAndUpdateOptions, ReturnDocument}
import org.bson.Document

import scala.concurrent.Await
import scala.concurrent.duration._

// -----------------------------------------------------------------------
// MongoHelper wraps the raw MongoDB Scala driver.
// Every method blocks with Await so you can follow execution step by step.
// In production you'd keep things async, but blocking keeps the demo clear.
// -----------------------------------------------------------------------
object MongoHelper {

  // --- Connection setup ---------------------------------------------------
  // Connects to a local MongoDB instance on the default port 27017.
  private val client: MongoClient = MongoClient(
    "mongoDBURL"
  )

  // Database: "testDB"   Collection: "users"
  private val db: MongoDatabase = client.getDatabase("testDB")
  private val col: MongoCollection[Document] = db.getCollection("users")

  // How long to wait for each DB call before throwing a timeout exception
  private val timeout: Duration = 10.seconds

  // -----------------------------------------------------------------------
  // Helpers: convert between User  <-->  MongoDB Document
  // -----------------------------------------------------------------------

  /** Turn a User case class into a BSON Document for insertion */
  private def toDocument(u: User): Document =
    new Document()
      .append("_id", u.id) // store our own id as _id so lookups are simple
      .append("name", u.name)
      .append("email", u.email)
      .append("age", u.age)

  /** Turn a MongoDB Document back into a User case class */
  private def fromDocument(doc: Document): User =
    User(
      id = doc.getString("_id"),
      name = doc.getString("name"),
      email = doc.getString("email"),
      age = doc.getInteger("age")
    )

  // -----------------------------------------------------------------------
  // CREATE
  // -----------------------------------------------------------------------

  /** Insert a single User. Returns the inserted id on success. */
  def createUser(user: User): String = {
    val doc = toDocument(user)
    // insertOne() returns an Observable[InsertOneResult]; head() takes the first (and only) result
    Await.result(col.insertOne(doc).head(), timeout)
    println(s"[CREATE] Inserted user with id='${user.id}'")
    user.id
  }

  // -----------------------------------------------------------------------
  // READ — single
  // -----------------------------------------------------------------------

  /** Find one user by their id. Returns Some(User) or None. */
  def readUser(id: String): Option[User] = {
    // find() with a filter; headOption() gives Some(doc) or None without throwing
    val result = Await.result(col.find(equal("_id", id)).headOption(), timeout)
    result
      .map { doc =>
        val user = fromDocument(doc)
        println(s"[READ]   Found: $user")
        user
      }
      .orElse {
        println(s"[READ]   No user found with id='$id'")
        None
      }
  }

  // -----------------------------------------------------------------------
  // READ — all
  // -----------------------------------------------------------------------

  /** Fetch every document in the collection. Returns a List[User]. */
  def readAllUsers(): List[User] = {
    // toFuture() collects the entire Observable into a Seq
    val docs = Await.result(col.find().toFuture(), timeout)
    val users = docs.map(fromDocument).toList
    println(s"[READ ALL] Found ${users.size} user(s):")
    users.foreach(u => println(s"  -> $u"))
    users
  }

  // -----------------------------------------------------------------------
  // UPDATE
  // -----------------------------------------------------------------------

  /** Update a user's name, email, and age by id. Uses findOneAndUpdate so we
    * can echo back the updated document. Returns Some(updatedUser) or None if
    * the id didn't exist.
    */
  def updateUser(
      id: String,
      name: String,
      email: String,
      age: Int
  ): Option[User] = {
    val updateOps = combine(
      set("name", name),
      set("email", email),
      set("age", age)
    )
    // ReturnDocument.AFTER → return the document AFTER the update is applied
    val options = FindOneAndUpdateOptions().returnDocument(ReturnDocument.AFTER)

    val result = Await.result(
      col.findOneAndUpdate(equal("_id", id), updateOps, options).headOption(),
      timeout
    )

    result
      .map { doc =>
        val updated = fromDocument(doc)
        println(s"[UPDATE] Updated user: $updated")
        updated
      }
      .orElse {
        println(s"[UPDATE] No user found with id='$id' — nothing updated")
        None
      }
  }

  // -----------------------------------------------------------------------
  // DELETE
  // -----------------------------------------------------------------------

  /** Delete a user by id. Returns true if a document was actually deleted. */
  def deleteUser(id: String): Boolean = {
    val result = Await.result(col.deleteOne(equal("_id", id)).head(), timeout)
    val deleted = result.getDeletedCount > 0
    if (deleted) println(s"[DELETE] Deleted user with id='$id'")
    else println(s"[DELETE] No user found with id='$id' — nothing deleted")
    deleted
  }

  // -----------------------------------------------------------------------
  // Utility: drop the whole collection (handy to start fresh)
  // -----------------------------------------------------------------------
  def dropCollection(): Unit = {
    Await.result(col.drop().head(), timeout)
    println("[UTIL]   Collection 'users' dropped (fresh start)")
  }

  /** Always call this when you're done to cleanly close the connection. */
  def close(): Unit = client.close()
}
