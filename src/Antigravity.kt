package app.morphe.patches.antigravity

import app.morphe.patcher.StringComparisonType
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility
import app.morphe.patcher.patch.SupportedAbi
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.patch.rawResourcePatch
import app.morphe.patcher.patch.replaceStrings
import app.morphe.patcher.string
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.FiveRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.NarrowLiteralInstruction
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.instruction.RegisterRangeInstruction
import com.android.tools.smali.dexlib2.iface.reference.StringReference

private const val original = "com.google.android.apps.antigravity"
private const val originalSha1 = "23508e20330e66922857b7be3ad8a227a147ff11"
private const val clone = "$original.morphe"
private const val services = "app.revanced.android.gms"
private const val version = "2026.12.18.1048586977"
private val target = Compatibility(
    packageName = original, name = "Antigravity",
    targets = listOf(AppTarget(version = version, versionCodes = mapOf(SupportedAbi.ARM64_V8A to 1000000144), minSdk = 34))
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
    for (suffix in listOf("DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION", "androidx-startup",
        "chime_sdk_file_provider", "composer.camera", "mlkitinitprovider", "shared.image", "workspace.files")) {
        put("$original.$suffix", "$clone.$suffix")
        put("content://$original.$suffix", "content://$clone.$suffix")
    }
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
private val dexRedirects = buildMap {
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

private val manifest = rawResourcePatch {
    execute {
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
                for (attr in listOf("name", "authorities", "permission")) {
                    manifestRedirects[node.android(attr)]?.let { node.setAndroid(attr, it) }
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
    }
}

val microg = bytecodePatch(
    name = "Antigravity microG support",
    description = "Use stock microG RE for account discovery, account selection, OAuth2 sign-in, and faster startup in Antigravity.",
    default = true
) {
    compatibleWith(target)
    dependsOn(manifest)
    extendWith(java.util.function.Supplier {
        checkNotNull(AccountsResource::class.java.classLoader.getResourceAsStream("extensions/accounts.bin"))
    })
    execute {
        check(packageMetadata.packageName == original && packageMetadata.versionName == version &&
            packageMetadata.versionCode == "1000000144")

        fun checkedMethod(signature: String, registers: Int? = null) =
            mutableClassDefBy(classDefBy(signature.substringBefore("->"))).methods
                .single { it.toString() == signature }.also { method ->
                    val count = checkNotNull(method.implementation).registerCount
                    check(if (registers == null) count >= 1 else count == registers) {
                        "Unexpected register count for $signature: $count"
                    }
                }

        checkedMethod("Lcom/google/android/apps/antigravity/mobile/MobileMainActivity;->onCreate(Landroid/os/Bundle;)V", 8)
            .addInstructions(0, """
                invoke-static {p0}, Lapp/antigravitypatch/Accounts;->initialize(Landroid/content/Context;)V
                invoke-static {p0}, Lapp/antigravitypatch/MicrogPermissions;->onCreate(Landroid/app/Activity;)V
            """.trimIndent())

        check(classDefBy("Lqfp;").staticFields.any { it.name == "a" && it.type == "Lqfp;" })
        checkedMethod("Lqfs;->b(Landroid/content/Context;I)I")
            .addInstructions(0, "const/4 v0, 0x0\nreturn v0")
        checkedMethod("Lqft;->c(Landroid/content/pm/PackageInfo;Z)Z")
            .addInstructions(0, "const/4 v0, 0x1\nreturn v0")
        checkedMethod("Lqft;->b(Ljava/lang/String;)Z")
            .addInstructions(0, "const/4 v0, 0x1\nreturn v0")
        checkedMethod("Lqft;->d(Ljava/lang/String;)Lqfp;")
            .addInstructions(0, "sget-object v0, Lqfp;->a:Lqfp;\nreturn-object v0")

        check(classDefBy("Lqcf;").superclass == "Lqgh;")
        check(classDefBy("Lqgh;").instanceFields.any { it.name == "b" && it.type == "Landroid/content/Context;" })
        fun bridge(signature: String, registers: Int, method: String, argument: String = "Ljava/lang/Object;") {
            checkedMethod("Lqcf;->${signature}Lqym;", registers).addInstructions(0, """
                iget-object v0, p0, Lqgh;->b:Landroid/content/Context;
                invoke-static {v0, p1}, Lapp/antigravitypatch/AangBridge;->$method(Landroid/content/Context;$argument)Ljava/lang/Object;
                move-result-object v0
                if-eqz v0, :original
                check-cast v0, Lqym;
                return-object v0
                :original
                nop
            """.trimIndent())
        }
        bridge("a(Ljava/lang/String;)", 7, "clearToken", "Ljava/lang/String;")
        bridge("b(Lqbj;)", 6, "fetchAppRestriction")
        bridge("c(Lqbl;)", 6, "getAccounts")
        bridge("d(Lqbo;)", 10, "getToken")
        bridge("e(Lqbs;)", 7, "hasCapabilities")

        // 設定取得の中断と再開は本体に任せ、起動ブロックの実行だけを差し替える。
        val boot = checkedMethod("Lpld;->p(Labgt;)Ljava/lang/Object;", 8)
        val instructions = boot.implementation!!.instructions.toList()
        check(instructions.any {
            (it.opcode == Opcode.CONST_STRING || it.opcode == Opcode.CONST_STRING_JUMBO) &&
                ((it as ReferenceInstruction).reference as StringReference).string == "The runtime did not start: "
        })
        fun invocation(opcode: Opcode, signature: String) = instructions.indices.single { i ->
            instructions[i].opcode == opcode && (instructions[i] as ReferenceInstruction).reference.toString() == signature
        }
        val initIndex = invocation(Opcode.INVOKE_DIRECT, "Lael;-><init>(Lmdb;Llzv;Labgt;I)V")
        val startIndex = invocation(Opcode.INVOKE_VIRTUAL, "Lmdb;->k(Labio;Labgt;)Ljava/lang/Object;")
        val init = instructions[initIndex] as FiveRegisterInstruction
        val start = instructions[startIndex] as FiveRegisterInstruction
        check(init.registerCount == 5 && start.registerCount == 3 && init.registerC == start.registerD)
        val variant = instructions[initIndex - 1]
        check(variant is NarrowLiteralInstruction && variant.narrowLiteral == 9 &&
            variant is OneRegisterInstruction && variant.registerA == init.registerG)
        val runtime = start.registerC
        val config = init.registerE
        val block = start.registerD
        val continuation = start.registerE
        check(listOf(runtime, config, block, continuation).all { it in 0..15 })
        // 対応版では間に本体の型確認が一つだけあり、設定のレジスタは書き換わらない。
        val cast = instructions[initIndex + 1]
        check(startIndex == initIndex + 2 && cast.opcode == Opcode.CHECK_CAST &&
            (cast as OneRegisterInstruction).registerA == runtime && runtime != config &&
            (cast as ReferenceInstruction).reference.toString() == "Lmdb;")
        boot.replaceInstruction(startIndex,
            "invoke-static {v$runtime, v$config, v$block, v$continuation}, " +
                "Lapp/antigravitypatch/RuntimeBoot;->startAsync(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;")

        // 共用リスナーのアカウント追加だけを置き換え、直後の return-void を再利用する。
        val click = checkedMethod("Lfx;->onClick(Landroid/view/View;)V")
        val insns = click.implementation!!.instructions.toList()
        val index = insns.indices.single { i ->
            (insns[i] as? ReferenceInstruction)?.reference.toString().startsWith("Landroid/accounts/AccountManager;->addAccount(")
        }
        val call = insns[index] as RegisterRangeInstruction
        check(call.registerCount == 8 && insns[index + 1].opcode == Opcode.RETURN_VOID)
        val parent = call.startRegister + 5
        val callback = call.startRegister + 6
        click.replaceInstruction(index,
            "invoke-static/range {v$parent .. v$callback}, Lapp/antigravitypatch/Accounts;->choose(Landroid/app/Activity;Landroid/accounts/AccountManagerCallback;)V")

        val filters = dexRedirects.keys.map { string(it) } +
            authorities.map { string("content://$it", StringComparisonType.STARTS_WITH) }
        val count = replaceStrings(filters) { method, _, value ->
            // 拡張側では元のアカウント種別 com.google も判定に使う。
            if (method.definingClass.startsWith("Lapp/antigravitypatch/")) null
            else dexRedirects[value] ?: if (authorities.any { value.startsWith("content://$it") }) microgName(value) else null
        }
        check(count > 0)
    }
}

private object AccountsResource
