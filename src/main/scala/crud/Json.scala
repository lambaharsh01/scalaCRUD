package crud

// Manual JSON helpers — no extra library needed.
// Keeps the project dependency-free beyond the MongoDB driver.
object Json {

  // ── Serialise ────────────────────────────────────────────────────────────

  def fromUser(u: User): String =
    s"""{"id":"${u.id}","name":"${esc(u.name)}","email":"${esc(
        u.email
      )}","age":${u.age}}"""

  def fromUsers(users: List[User]): String =
    users.map(fromUser).mkString("[", ",", "]")

  def error(msg: String): String =
    s"""{"error":"${esc(msg)}"}"""

  def ok(msg: String): String =
    s"""{"message":"${esc(msg)}"}"""

  // ── Deserialise ──────────────────────────────────────────────────────────
  // A tiny hand-rolled parser — no reflection, no macros, easy to follow.

  def parseUser(body: String): Either[String, User] =
    try {
      val id = extract(body, "id")
      val name = extract(body, "name")
      val email = extract(body, "email")
      val age = extractInt(body, "age")

      if (id.isEmpty || name.isEmpty || email.isEmpty)
        Left("Fields 'id', 'name', 'email', and 'age' are all required")
      else
        Right(User(id, name, email, age))
    } catch {
      case _: Exception => Left("Invalid JSON body")
    }

  def parseUpdateFields(body: String): Either[String, (String, String, Int)] =
    try {
      val name = extract(body, "name")
      val email = extract(body, "email")
      val age = extractInt(body, "age")

      if (name.isEmpty || email.isEmpty)
        Left("Fields 'name', 'email', and 'age' are required for update")
      else
        Right((name, email, age))
    } catch {
      case _: Exception => Left("Invalid JSON body")
    }

  // ── Private helpers ──────────────────────────────────────────────────────

  // Extracts the value of a string field: "key":"value"
  private def extract(json: String, key: String): String = {
    val pattern = s""""$key"\\s*:\\s*"([^"]*)"""".r
    pattern.findFirstMatchIn(json).map(_.group(1)).getOrElse("")
  }

  // Extracts the value of a numeric field: "key":123
  private def extractInt(json: String, key: String): Int = {
    val pattern = s""""$key"\\s*:\\s*(\\d+)""".r
    pattern.findFirstMatchIn(json).map(_.group(1).toInt).getOrElse(0)
  }

  // Escape special characters inside JSON strings
  private def esc(s: String): String =
    s.replace("\\", "\\\\").replace("\"", "\\\"")
}
