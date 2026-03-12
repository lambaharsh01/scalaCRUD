package crud

import com.sun.net.httpserver.{HttpExchange, HttpHandler}
import java.io.{OutputStream, PrintWriter, StringWriter}
import java.nio.charset.StandardCharsets

// ─────────────────────────────────────────────────────────────────────────────
// Router
//
// Routes:
//   POST   /users          → create user
//   GET    /users          → get all users
//   GET    /users/{id}     → get one user
//   PUT    /users/{id}     → update user
//   DELETE /users/{id}     → delete user
// ─────────────────────────────────────────────────────────────────────────────
class Router extends HttpHandler {

  override def handle(exchange: HttpExchange): Unit = {
    // Wrap everything so an uncaught exception always returns a 500
    // instead of silently hanging the connection
    try {
      val method = exchange.getRequestMethod.toUpperCase
      val path = exchange.getRequestURI.getPath.stripSuffix("/")

      // Split path into segments: "/users/user-1" → Array("", "users", "user-1")
      val parts = path.split("/")

      (method, parts) match {

        // POST /users — create
        case ("POST", Array("", "users")) =>
          val body = readBody(exchange)
          Json.parseUser(body) match {
            case Left(err)   => respond(exchange, 400, Json.error(err))
            case Right(user) =>
              UserRepository.create(user) match {
                case Left(err)      => respond(exchange, 409, Json.error(err))
                case Right(created) =>
                  respond(exchange, 201, Json.fromUser(created))
              }
          }

        // GET /users — get all
        case ("GET", Array("", "users")) =>
          val users = UserRepository.findAll()
          respond(exchange, 200, Json.fromUsers(users))

        // GET /users/{id} — get one
        case ("GET", Array("", "users", id)) =>
          UserRepository.findById(id) match {
            case Some(user) => respond(exchange, 200, Json.fromUser(user))
            case None       =>
              respond(exchange, 404, Json.error(s"User '$id' not found"))
          }

        // PUT /users/{id} — update
        case ("PUT", Array("", "users", id)) =>
          val body = readBody(exchange)
          Json.parseUpdateFields(body) match {
            case Left(err) => respond(exchange, 400, Json.error(err))
            case Right((name, email, age)) =>
              UserRepository.update(id, name, email, age) match {
                case Some(updated) =>
                  respond(exchange, 200, Json.fromUser(updated))
                case None =>
                  respond(exchange, 404, Json.error(s"User '$id' not found"))
              }
          }

        // DELETE /users/{id} — delete
        case ("DELETE", Array("", "users", id)) =>
          if (UserRepository.delete(id))
            respond(exchange, 200, Json.ok(s"User '$id' deleted"))
          else
            respond(exchange, 404, Json.error(s"User '$id' not found"))

        // 404 for anything else
        case _ =>
          respond(exchange, 404, Json.error(s"Route not found: $method $path"))
      }
    } catch {
      case e: Exception =>
        val sw = new StringWriter
        e.printStackTrace(new PrintWriter(sw))
        System.err.println(sw.toString)
        try respond(exchange, 500, Json.error("Internal server error"))
        catch { case _: Exception => () }
    }
  }

  // ── Helpers ───────────────────────────────────────────────────────────────

  private def readBody(exchange: HttpExchange): String = {
    val stream = exchange.getRequestBody
    val bytes = stream.readAllBytes()
    stream.close()
    new String(bytes, StandardCharsets.UTF_8)
  }

  private def respond(
      exchange: HttpExchange,
      status: Int,
      body: String
  ): Unit = {
    val bytes = body.getBytes(StandardCharsets.UTF_8)
    exchange.getResponseHeaders.set(
      "Content-Type",
      "application/json; charset=utf-8"
    )
    exchange.sendResponseHeaders(status, bytes.length)
    val out: OutputStream = exchange.getResponseBody
    out.write(bytes)
    out.close()

    // Log every request to the console so you can see what's happening
    println(
      s"${exchange.getRequestMethod.toUpperCase.padTo(6, ' ')} " +
        s"${exchange.getRequestURI.getPath.padTo(30, ' ')} → $status"
    )
  }
}
