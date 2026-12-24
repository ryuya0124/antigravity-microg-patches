package app.morphe.patches.antigravity

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.SupportedAbi
import app.morphe.patcher.patch.Compatibility
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.patch.rawResourcePatch
import app.morphe.patcher.patch.replaceStrings
import app.morphe.patcher.string
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.instruction.RegisterRangeInstruction

private const val original = "com.google.android.apps.antigravity"
private const val clone = "$original.morphe"
private const val services = "app.revanced.android.gms"
private const val version = "2026.12.18.1048586977"
private val target = Compatibility(
    packageName = original, name = "Antigravity",
    targets = listOf(AppTarget(version = version, versionCodes = mapOf(SupportedAbi.ARM64_V8A to 1000000144), minSdk = 34))
)
private val redirects = buildMap {
    put("com.google.android.gms", services)
    put("com.google", "app.revanced")
    for (suffix in listOf("DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION", "androidx-startup",
        "chime_sdk_file_provider", "composer.camera", "mlkitinitprovider", "shared.image", "workspace.files")) {
        put("$original.$suffix", "$clone.$suffix")
        put("content://$original.$suffix", "content://$clone.$suffix")
    }
}

private val manifest = rawResourcePatch {
    execute {
        renameRawTablePackage(original, clone)
        editManifest { doc ->
            check(doc.root.attribute("package") == original)
            doc.root.setAttribute("package", clone)
            val app = doc.elements("application").single()
            app.setAndroid("label", "Antigravity (Morphe)")
            app.addChild("activity").apply {
                setAndroid("name", "app.antigravitypatch.Picker")
                setAndroidBoolean("exported", false)
            }
            val queries = doc.elements("queries").firstOrNull() ?: doc.root.addChild("queries")
            queries.addChild("package").setAndroid("name", services)
            for (node in doc.elements("*")) {
                for (attr in listOf("name", "authorities", "permission")) {
                    redirects[node.android(attr)]?.let { node.setAndroid(attr, it) }
                }
            }
        }
    }
}

val microg = bytecodePatch(
    name = "Antigravity microG support",
    description = "Preview: choose or add a microG RE account. Antigravity sign-in is not yet supported.",
    default = true
) {
    compatibleWith(target)
    dependsOn(manifest)
    extendWith(java.util.function.Supplier {
        checkNotNull(AccountsResource::class.java.classLoader.getResourceAsStream("extensions/accounts.bin"))
    })
    execute {
        check(packageMetadata.packageName == original && packageMetadata.versionName == version && packageMetadata.versionCode.toString() == "1000000144")
        val activity = mutableClassDefBy(classDefBy("Lcom/google/android/apps/antigravity/mobile/MobileMainActivity;"))
        activity.methods.single { it.toString().endsWith("->onCreate(Landroid/os/Bundle;)V") }
            .addInstructions(0, "invoke-static {p0}, Lapp/antigravitypatch/Accounts;->initialize(Landroid/content/Context;)V")
        val reader = mutableClassDefBy(classDefBy("Ljaa;")).methods.single {
            it.toString() == "Ljaa;->i(Labgt;)Ljava/lang/Object;"
        }
        check(checkNotNull(reader.implementation).registerCount == 6)
        reader.addInstructions(0, """
            invoke-static {}, Lapp/antigravitypatch/Accounts;->signedOut()Ljava/util/List;
            move-result-object v0
            if-eqz v0, :normal
            return-object v0
            :normal
            nop
        """.trimIndent())
        // Only replace the OneGoogle add-account branch, never other actions
        // in this shared click listener. The Activity is argument 5 (including receiver).
        val click = mutableClassDefBy(classDefBy("Lfx;")).methods.single {
            it.toString() == "Lfx;->onClick(Landroid/view/View;)V"
        }
        val insns = click.implementation!!.instructions.toList()
        val index = insns.indices.single { i ->
            (insns[i] as? ReferenceInstruction)?.reference.toString().startsWith("Landroid/accounts/AccountManager;->addAccount(")
        }
        val call = insns[index] as RegisterRangeInstruction
        check(call.registerCount == 8 && insns[index + 1].opcode.toString() == "RETURN_VOID")
        val parent = call.startRegister + 5
        click.addInstructions(index, """
            invoke-static/range {v$parent .. v$parent}, Lapp/antigravitypatch/Accounts;->choose(Landroid/app/Activity;)V
            return-void
        """.trimIndent())
        val count = replaceStrings(redirects.keys.map { string(it) }) { _, _, value -> redirects[value] }
        check(count > 0)
    }
}
private object AccountsResource
