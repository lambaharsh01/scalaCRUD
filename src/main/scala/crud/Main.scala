package crud

import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress

object Main extends App {

  val port = 8080
  val server = HttpServer.create(new InetSocketAddress(port), 0)

  // Mount the router at "/" — it handles all sub-paths internally
  server.createContext("/", new Router)

  // Use the default executor (creates a new thread per request — fine for dev)
  server.setExecutor(null)
  server.start()

  println("=" * 50)
  println(s"  Server running on http://localhost:$port")
  println("=" * 50)
  println("  Routes:")
  println("    POST   /users")
  println("    GET    /users")
  println("    GET    /users/{id}")
  println("    PUT    /users/{id}")
  println("    DELETE /users/{id}")
  println("=" * 50)
  println("  Press Ctrl+C to stop")
  println("")

  // Keep the JVM alive until Ctrl+C
  sys.addShutdownHook {
    println("\nShutting down...")
    server.stop(1)
    UserRepository.close()
    println("Done.")
  }
}
