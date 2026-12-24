package app.morphe.patches.antigravity

import app.morphe.patcher.StringComparisonType
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility
import app.morphe.patcher.patch.ResourcePatchContext
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.patch.classDefBy
import app.morphe.patcher.patch.rawResourcePatch
import app.morphe.patcher.patch.replaceStrings
import app.morphe.patcher.string
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.RegisterRangeInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import java.util.concurrent.ConcurrentHashMap

private const val original = "com.google.android.apps.antigravity"
private const val originalSha1 = "23508e20330e66922857b7be3ad8a227a147ff11"
private const val clone = "$original.morphe"
private const val services = "app.revanced.android.gms"
private const val version = "2026.12.18.1048586977"
private val target = Compatibility(
    packageName = original, name = "Antigravity",
    targets = listOf(AppTarget(version = version, minSdk = 34))
)

private val authorities = listOf(
    "com.google.android.gms.auth.accounts",
    "com.google.android.gms.chimera",
    "com.google.android.gms.fonts",
    "com.google.android.gms.phenotype",
    "com.google.android.gsf.gservices",
    "com.google.settings"
)

private fun microgName(name: String) = name.replaceFirst("com.google", "app.revanced")

private val manifestRedirects = buildMap {
    put("com.google.android.gms", services)
    put("com.google", "app.revanced")
    for (name in listOf(
        "com.google.android.providers.gsf.permission.READ_GSERVICES",
        "com.google.android.c2dm.permission.RECEIVE",
        "com.google.android.c2dm.permission.SEND",
        "com.google.android.c2dm.intent.RECEIVE",
        "com.google.android.gms.phenotype.UPDATE",
        "com.google.android.gms.permission.PHENOTYPE_UPDATE_BROADCAST"
    )) put(name, microgName(name))
}

// GetToken のコンポーネント名と auth.service.START は元の名前のまま使う。
private val serviceRedirects = buildMap {
    putAll(manifestRedirects)
    for (name in authorities + listOf(
        "com.google.android.googleapps.permission.GOOGLE_AUTH",
        "com.google.android.googleapps.permission.GOOGLE_AUTH.cp",
        "com.google.android.googleapps.permission.GOOGLE_AUTH.local",
        "com.google.android.googleapps.permission.GOOGLE_AUTH.mail",
        "com.google.android.googleapps.permission.GOOGLE_AUTH.writely",
        "com.google.android.gms.auth.permission.GOOGLE_ACCOUNT_CHANGE",
        "com.google.android.gms.phenotype.service.START",
        "com.google.android.gms.clearcut.service.START",
        "com.google.android.c2dm.intent.REGISTER",
        "com.google.android.c2dm.intent.REGISTRATION",
        "com.google.android.gms.common.account.CHOOSE_ACCOUNT",
        "com.google.android.gms.common.account.CHOOSE_ACCOUNT_USERTILE",
        "com.google.android.gms.auth.GOOGLE_SIGN_IN"
    )) put(name, microgName(name))
}

// パッチ間で GC が走っても、バイトコード側が取り出すまで作業ディレクトリごとに名前を保持する。
private val manifestNames = ConcurrentHashMap<String, Map<String, String>>()

@Suppress("DEPRECATION")
private val manifest = rawResourcePatch {
    execute { manifestNames[fileWorkspace.canonicalPath] = patchManifest() }
}

@Suppress("DEPRECATION")
private fun ResourcePatchContext.patchManifest(): Map<String, String> {
    val redirects = mutableMapOf<String, String>()
    fun redirect(name: String): String {
        if (!name.startsWith("$original.")) return manifestRedirects[name] ?: name
        return redirects.getOrPut(name) { clone + name.removePrefix(original) }
    }

    renameRawTablePackage(original, clone)
    editManifest { doc ->
        check(doc.root.attribute("package") == original)
        doc.root.setAttribute("package", clone)
        doc.root.removeAttribute("requiredSplitTypes")
        doc.root.removeAttribute("splitTypes")
        val app = doc.elements("application").single()
        app.setAndroid("label", "Antigravity (Morphe)")
        val metadata = app.children("meta-data")
        for (entry in metadata) {
            when (entry.android("name")) {
                "com.android.vending.splits", "com.android.vending.splits.required" -> entry.remove()
            }
        }
        val existingNames = app.children("meta-data").map { it.android("name") }.toSet()
        for ((name, value) in listOf(
            "$services.SPOOFED_PACKAGE_NAME" to original,
            "$services.SPOOFED_PACKAGE_SIGNATURE" to originalSha1,
            "app.revanced.MICROG_PACKAGE_NAME" to services
        )) {
            if (name !in existingNames) app.addChild("meta-data").apply {
                setAndroid("name", name)
                setAndroid("value", value)
            }
        }
        app.addChild("activity").apply {
            setAndroid("name", "app.antigravitypatch.Picker")
            setAndroidBoolean("exported", false)
        }
        for (node in doc.elements("*")) {
            val name = node.android("name")
            val replacement = when (node.tag) {
                "permission", "uses-permission" -> redirect(name)
                "action", "package", "category" -> manifestRedirects[name]
                else -> null
            }
            if (replacement != null && name != replacement) node.setAndroid("name", replacement)
            val permission = node.android("permission")
            val updated = redirect(permission)
            if (updated != permission) node.setAndroid("permission", updated)
            if (node.tag == "provider") {
                val value = node.android("authorities")
                val names = value.split(';').joinToString(";") { redirect(it.trim()) }
                if (names != value) node.setAndroid("authorities", names)
            }
        }
        for (permission in listOf("android.permission.GET_ACCOUNTS", "app.revanced.gms.EXTENDED_ACCESS")) {
            if (doc.root.children("uses-permission").none { it.android("name") == permission }) {
                doc.root.addChild("uses-permission").setAndroid("name", permission)
            }
        }
        val queries = doc.elements("queries").firstOrNull() ?: doc.root.addChild("queries")
        if (queries.children("package").none { it.android("name") == services }) {
            queries.addChild("package").setAndroid("name", services)
        }
    }
    return redirects
}

private fun redirectStrings(names: Map<String, String>) {
    val redirects = serviceRedirects + names
    val filters = redirects.keys.map { string(it) } +
        (authorities + names.keys).map { string("content://$it", StringComparisonType.STARTS_WITH) }
    val count = replaceStrings(filters) { method, _, value ->
        // 拡張側では元のアカウント種別 com.google も判定に使う。
        if (method.definingClass.startsWith("Lapp/antigravitypatch/")) null
        else if (value.startsWith("content://")) {
            val authority = value.removePrefix("content://").takeWhile { it !in "/?#" }
            when {
                authority in names -> value.replaceFirst(authority, names.getValue(authority))
                authorities.any { authority.startsWith(it) } -> microgName(value)
                else -> null
            }
        } else redirects[value]
    }
    check(count > 0)
}

private fun resolveAccountClick(): () -> Unit {
    val listener = anchoredClass("onegoogle_add_account_click")
    val click = listener.methods.single {
        it.name == "onClick" && it.signature("V", "Landroid/view/View;")
    }.checkedInstance()
    val body = click.code
    val index = body.indices.single { i ->
        val ref = body[i].ref as? MethodReference ?: return@single false
        ref.definingClass == "Landroid/accounts/AccountManager;" && ref.name == "addAccount" &&
            ref.signature("Landroid/accounts/AccountManagerFuture;", STRING, STRING, "[$STRING",
                "Landroid/os/Bundle;", "Landroid/app/Activity;", "Landroid/accounts/AccountManagerCallback;",
                "Landroid/os/Handler;")
    }
    check(body[index].opcode == Opcode.INVOKE_VIRTUAL_RANGE && body[index + 1].opcode == Opcode.RETURN_VOID)
    val call = body[index] as RegisterRangeInstruction
    check(call.registerCount == 8)
    val parent = call.startRegister + 5
    val callback = call.startRegister + 6
    // 共用リスナーのアカウント追加だけを置き換え、直後の return-void を再利用する。
    return {
        mutable(click).replaceInstruction(index,
            "invoke-static/range {v$parent .. v$callback}, Lapp/antigravitypatch/Accounts;->choose(Landroid/app/Activity;Landroid/accounts/AccountManagerCallback;)V")
    }
}

private fun resolveServices(): () -> Unit {
    val availability = anchoredMethod("gms_availability") { it.signature("I", CONTEXT, "I") }
    val verify = anchoredMethod("gms_certificate_verifier") { it.signature("Z", "Landroid/content/pm/PackageInfo;", "Z") }
    check(availability.isPublic && availability.isStatic && verify.isStatic)
    val verifier = classDefBy(verify.definingClass)
    val trusted = verifier.methods.single { it.signature("Z", STRING) }.checkedInstance()
    val remote = verifier.methods.single {
        it.params == listOf(STRING) && it.returnType.startsWith('L') &&
            it.hasString("Failed to get Google certificates from remote")
    }.checkedInstance()
    val success = classDefBy(remote.returnType).singletonField()
    for (method in listOf(availability, verify, trusted, remote)) {
        check(checkNotNull(method.implementation).registerCount >= 1) { method }
    }
    return {
        mutable(availability).addInstructions(0, "const/4 v0, 0x0\nreturn v0")
        mutable(verify).addInstructions(0, "const/4 v0, 0x1\nreturn v0")
        mutable(trusted).addInstructions(0, "const/4 v0, 0x1\nreturn v0")
        mutable(remote).addInstructions(0, "sget-object v0, $success\nreturn-object v0")
    }
}

@Suppress("DEPRECATION")
val microg = bytecodePatch(
    name = "Antigravity microG support",
    description = "Use stock microG RE for account discovery, account selection, OAuth2 sign-in, and faster startup in Antigravity.",
    default = true
) {
    compatibleWith(target)
    dependsOn(manifest)
    extendWith(java.util.function.Supplier { extensionResource("accounts.bin") })
    execute {
        check(packageMetadata.packageName == original)

        val redirects = checkNotNull(manifestNames.remove(fileWorkspace.canonicalPath))
        // すべての対象を確認してから DEX を書き換える。
        val activity = classDefBy("Lcom/google/android/apps/antigravity/mobile/MobileMainActivity;")
        val onCreate = activity.methods.single { it.name == "onCreate" && it.signature("V", "Landroid/os/Bundle;") }
        check(!onCreate.isStatic && onCreate.implementation != null)
        val installServices = resolveServices()
        val aang = resolveAang()
        val installAccountClick = resolveAccountClick()
        val runtime = resolveRuntime()

        injectSymbols(aang.symbols + runtime.symbols)
        mutable(onCreate).addInstructions(0, """
            invoke-static/range {p0 .. p0}, Lapp/antigravitypatch/Accounts;->initialize(Landroid/content/Context;)V
            invoke-static/range {p0 .. p0}, Lapp/antigravitypatch/MicrogPermissions;->onCreate(Landroid/app/Activity;)V
        """.trimIndent())
        installServices()
        aang.install()
        installAccountClick()
        runtime.install()
        redirectStrings(redirects)
    }
}

private object PatchResources

internal fun extensionResource(name: String) =
    checkNotNull(PatchResources::class.java.classLoader.getResourceAsStream("extensions/$name")) { name }
