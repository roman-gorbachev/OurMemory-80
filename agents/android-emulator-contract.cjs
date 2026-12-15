const { randomUUID } = require("node:crypto")
const assert = require("node:assert/strict")
const auth = "http://127.0.0.1:9099/identitytoolkit.googleapis.com/v1/accounts:signUp?key=demo"
const root = "http://127.0.0.1:9000/OurMemory"
const namespace = "demo-ourmemory-default-rtdb"

async function account() {
    const response = await fetch(auth, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ email: randomUUID() + "@example.invalid", password: randomUUID(), returnSecureToken: true })
    })
    assert.equal(response.status, 200)
    return response.json()
}

async function database(path, method, user, data, expected = 200) {
    const url = new URL(root + path + ".json")
    url.searchParams.set("ns", namespace)
    if (user) url.searchParams.set("auth", user.idToken)
    const result = await fetch(url, {
        method,
        redirect: "error",
        headers: user ? {} : { Authorization: "Bearer owner" },
        body: JSON.stringify(data)
    })
    assert.equal(result.status, expected, method + " " + path.split("/")[1])
    return result.json()
}

async function test() {
    const a = await account()
    const b = await account()
    const favorite = "/Users/" + a.localId + "/favorites/123"
    const admin = "/Admins/" + a.localId
    const veteran = "Veterans/veteran123"
    const version = "EditVersions/" + veteran
    const id = randomUUID()
    const path = "Submissions/" + id
    const submission = {
        id, authorUid: b.localId, veteranId: "123", text: "demo", status: "pending",
        createdAt: Date.now(), contact: "demo"
    }
    await database("", "PATCH", null, {
        [admin.slice(1)]: true, [path]: submission,
        [veteran]: { name: "Demo", id: "123", category: "War" }, [version]: 1
    })
    await database(favorite, "PUT", a, true)
    await database(favorite, "GET", b, undefined, 401)
    assert.equal(await database(favorite, "GET", a), true)
    const edit = { [veteran + "/name"]: "Test", [version]: 2 }
    await database("", "PATCH", a, edit)
    await database("", "PATCH", a, { ...edit, [veteran + "/name"]: "stale" }, 401)
    const decision = {
        [path + "/status"]: "approved",
        [path + "/reviewedBy"]: "",
        [path + "/reviewedAt"]: { ".sv": "timestamp" },
        [path + "/reply"]: "demo",
        ["ReviewReceipts/" + id]: { reviewerUid: a.localId, operationId: randomUUID() },
        [veteran + "/veteransInfo"]: ["demo"],
        [version]: 3
    }
    await database("", "PATCH", a, decision)
    await database("", "PATCH", a, { ...decision, [version]: 4 }, 401)
    await database("", "PATCH", a, { ...edit, [version]: 3 }, 401)
    assert.equal(await database("/" + version, "GET", a), 3)
    assert.equal(await database("/" + veteran + "/name", "GET", a), "Test")
    await database(admin, "DELETE", null)
    await database("/" + path, "GET", a, undefined, 401)
    console.log("OK demo-ourmemory account separation, conflicting writes, moderation, revocation")
}

test().catch(error => {
    console.error(error.message)
    process.exitCode = 1
})
