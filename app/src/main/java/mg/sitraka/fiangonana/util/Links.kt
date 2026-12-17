package mg.sitraka.fiangonana.util

import android.content.Context
import android.content.Intent
import android.net.Uri

object Links {
    private fun start(ctx: Context, i: Intent): Boolean = try {
        ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (e: Exception) {
        false
    }

    fun dial(ctx: Context, number: String) {
        val n = number.filter { it.isDigit() || it == '+' }
        start(ctx, Intent(Intent.ACTION_DIAL, Uri.parse("tel:$n")))
    }

    /** 0341234567 -> 261341234567 */
    fun international(number: String): String {
        val digits = number.filter { it.isDigit() }
        return when {
            number.trim().startsWith("+") -> digits
            digits.startsWith("00") -> digits.drop(2)
            digits.startsWith("0") -> "261" + digits.drop(1)
            else -> digits
        }
    }

    fun whatsapp(ctx: Context, number: String) {
        val uri = Uri.parse("https://wa.me/${international(number)}")
        if (start(ctx, Intent(Intent.ACTION_VIEW, uri).setPackage("com.whatsapp"))) return
        if (start(ctx, Intent(Intent.ACTION_VIEW, uri).setPackage("com.whatsapp.w4b"))) return
        start(ctx, Intent(Intent.ACTION_VIEW, uri))
    }

    fun email(ctx: Context, address: String) {
        val uri = Uri.parse("mailto:$address")
        if (start(ctx, Intent(Intent.ACTION_SENDTO, uri).setPackage("com.google.android.gm"))) return
        start(ctx, Intent(Intent.ACTION_SENDTO, uri))
    }

    private fun fbTarget(link: String): String {
        val uri = Uri.parse(link.trim())
        uri.getQueryParameter("id")?.let { return it }
        return uri.pathSegments.lastOrNull { it.isNotBlank() } ?: link.trim()
    }

    /** Messenger (ou Messenger Lite), sinon Facebook / navigateur */
    fun messenger(ctx: Context, link: String) {
        val l = link.trim()
        val full = if (l.startsWith("http")) l else "https://$l"
        val m = Uri.parse("https://m.me/${fbTarget(full)}")
        if (start(ctx, Intent(Intent.ACTION_VIEW, m).setPackage("com.facebook.orca"))) return
        if (start(ctx, Intent(Intent.ACTION_VIEW, m).setPackage("com.facebook.mlite"))) return
        if (start(ctx, Intent(Intent.ACTION_VIEW, Uri.parse(full)).setPackage("com.facebook.katana"))) return
        if (start(ctx, Intent(Intent.ACTION_VIEW, Uri.parse(full)).setPackage("com.facebook.lite"))) return
        start(ctx, Intent(Intent.ACTION_VIEW, Uri.parse(full)))
    }
}
