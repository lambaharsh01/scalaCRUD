package crud

// The User document stored in MongoDB
case class User(
    id: String,
    name: String,
    email: String,
    age: Int
)
