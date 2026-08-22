package com.icelegendsadventure.icelegendsgame.rime.wire

import android.graphics.Rect
import android.view.View
import android.webkit.JavascriptInterface
import android.webkit.WebView
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsAnimationCompat
import androidx.core.view.WindowInsetsCompat
import kotlin.math.max
import kotlin.math.min

/**
 * Landscape-safe keyboard pan. Slides the WebView; never shrinks it.
 * IME insets are often 0 on immersive windows — visible frame + animation fill the gap.
 */
internal class RimePan(private val host: View) {

    private var web: WebView? = null
    private var fieldTop = -1f
    private var fieldBottom = -1f
    private var framed = false
    private var kb = 0
    private var riding = false
    private var declared = 0
    private var settled = 0

    private val ping = Runnable {
        web?.evaluateJavascript("window.__rmKbPing&&window.__rmKbPing();", null)
    }

    fun install() {
        ViewCompat.setOnApplyWindowInsetsListener(host) { view, insets ->
            val raw = insets.toWindowInsets()?.displayCutout
            val cut = insets.getInsets(WindowInsetsCompat.Type.displayCutout())
            view.setPadding(
                maxOf(cut.left, raw?.safeInsetLeft ?: 0),
                maxOf(cut.top, raw?.safeInsetTop ?: 0),
                maxOf(cut.right, raw?.safeInsetRight ?: 0),
                maxOf(cut.bottom, raw?.safeInsetBottom ?: 0),
            )
            if (!riding) {
                settle(measuredKb(insets))
                slide(smooth = kb > 0)
                if (kb > 0) ask(160L)
            }
            stripIme(insets)
        }
        ViewCompat.setWindowInsetsAnimationCallback(
            host,
            object : WindowInsetsAnimationCompat.Callback(DISPATCH_MODE_STOP) {
                override fun onPrepare(animation: WindowInsetsAnimationCompat) {
                    if (animation.typeMask and WindowInsetsCompat.Type.ime() != 0) riding = true
                }

                override fun onStart(
                    animation: WindowInsetsAnimationCompat,
                    bounds: WindowInsetsAnimationCompat.BoundsCompat,
                ): WindowInsetsAnimationCompat.BoundsCompat {
                    if (animation.typeMask and WindowInsetsCompat.Type.ime() != 0) {
                        declared = bounds.upperBound.bottom
                    }
                    return bounds
                }

                override fun onProgress(
                    insets: WindowInsetsCompat,
                    running: MutableList<WindowInsetsAnimationCompat>,
                ): WindowInsetsCompat {
                    if (riding) {
                        rise(measuredKb(insets))
                        slide(smooth = false)
                    }
                    return insets
                }

                override fun onEnd(animation: WindowInsetsAnimationCompat) {
                    if (animation.typeMask and WindowInsetsCompat.Type.ime() == 0) return
                    riding = false
                    declared = 0
                    ViewCompat.requestApplyInsets(host)
                    if (kb > 0) ask(160L) else slide(smooth = false)
                }
            },
        )
        host.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            if (riding) return@addOnLayoutChangeListener
            val next = measuredKb(ViewCompat.getRootWindowInsets(host))
            if (next != kb) {
                settle(next)
                slide(smooth = false)
                if (kb > 0) ask(90L)
            }
        }
        ViewCompat.requestApplyInsets(host)
    }

    fun bind(view: WebView) {
        web = view
        wipe()
        view.translationY = 0f
        view.addJavascriptInterface(FocusBridge(), BRIDGE)
    }

    fun wipe() {
        host.removeCallbacks(ping)
        fieldTop = -1f
        fieldBottom = -1f
        framed = false
        slide(smooth = false)
    }

    fun afterTurn() {
        wipe()
        settled = 0
        if (kb > 0) ask(160L)
    }

    val sheet: String = SCRIPT

    private fun ask(delay: Long) {
        host.removeCallbacks(ping)
        host.postDelayed(ping, delay)
    }

    private fun settle(height: Int) {
        kb = height
        if (height > 0) settled = height
    }

    private fun rise(height: Int) {
        val rest = if (settled > 0) settled else declared
        kb = if (rest > 0) min(height, rest) else height
    }

    private fun measuredKb(insets: WindowInsetsCompat?): Int {
        val fromIme = insets?.getInsets(WindowInsetsCompat.Type.ime())?.bottom ?: 0
        if (fromIme > 0) return fromIme
        val frame = Rect()
        host.getWindowVisibleDisplayFrame(frame)
        val gap = host.rootView.height - frame.bottom
        val floor = (68f * host.resources.displayMetrics.density).toInt()
        return if (gap >= floor) gap else 0
    }

    private fun stripIme(insets: WindowInsetsCompat): WindowInsetsCompat =
        runCatching {
            WindowInsetsCompat.Builder(insets)
                .setInsets(WindowInsetsCompat.Type.ime(), Insets.NONE)
                .setVisible(WindowInsetsCompat.Type.ime(), false)
                .build()
        }.getOrDefault(insets)

    private fun slide(smooth: Boolean) {
        val view = web ?: return
        val target = -shift(view)
        view.animate().cancel()
        if (smooth && view.translationY != target) {
            view.animate().translationY(target).setDuration(140L).start()
        } else {
            view.translationY = target
        }
    }

    private fun shift(view: View): Float {
        val height = kb
        val span = view.height
        if (height <= 0 || span <= 0 || fieldBottom < 0f) return 0f
        val aim: Float
        val cap: Float
        if (framed) {
            aim = fieldBottom
            cap = min(height.toFloat(), max(0f, fieldTop))
        } else {
            aim = min(fieldBottom, fieldTop + 92f * view.resources.displayMetrics.density)
            cap = height.toFloat()
        }
        return (aim - (span - height)).coerceIn(0f, cap)
    }

    private inner class FocusBridge {
        @JavascriptInterface
        fun mark(frame: Boolean, top: Double, bottom: Double) {
            val view = web ?: return
            view.post {
                framed = frame
                fieldTop = top.toFloat()
                fieldBottom = bottom.toFloat()
                if (kb > 0) slide(smooth = !riding)
            }
        }
    }

    companion object {
        const val BRIDGE = "RmFocus"
        private val SCRIPT = """
        (function(){
          if(window.__rmKbHook) return; window.__rmKbHook=1;
          var SKIP={checkbox:1,radio:1,button:1,submit:1,reset:1,file:1,range:1,hidden:1};
          function isField(node){
            if(!node) return false;
            var tag=node.tagName;
            if(tag==='INPUT') return !SKIP[(node.type||'text').toLowerCase()];
            return tag==='TEXTAREA'||node.isContentEditable===true;
          }
          function caretBox(node, win){
            if(node.isContentEditable){
              try{
                var sel=win.getSelection();
                if(sel&&sel.rangeCount){
                  var box=sel.getRangeAt(0).getBoundingClientRect();
                  if(box&&box.height>0) return box;
                }
              }catch(err){}
            }
            return node.getBoundingClientRect();
          }
          function locate(){
            var node=document.activeElement, win=window, lift=0, hops=0;
            while(node&&(node.tagName==='IFRAME'||node.tagName==='FRAME')&&hops++<4){
              var outer=node.getBoundingClientRect(), innerDoc=null;
              try{innerDoc=node.contentDocument;}catch(err){innerDoc=null;}
              var inner=innerDoc?innerDoc.activeElement:null;
              if(!inner||inner===innerDoc.body){
                return {framed:true,top:lift+outer.top,bot:lift+outer.bottom};
              }
              bindDoc(innerDoc);
              win=node.contentWindow||win;
              lift+=outer.top;
              node=inner;
            }
            if(!isField(node)) return null;
            var rect=caretBox(node,win);
            return {framed:false,top:lift+rect.top,bot:lift+rect.bottom};
          }
          function pulse(){
            var spot=locate();
            if(!spot) return;
            var port=window.visualViewport;
            var shift=port?port.offsetTop:0;
            var zoom=(port&&port.scale)?port.scale:1;
            var px=(window.devicePixelRatio||1)*zoom;
            try{ RmFocus.mark(spot.framed,(spot.top-shift)*px,(spot.bot-shift+10)*px); }catch(err){}
          }
          window.__rmKbPing=pulse;
          function bindDoc(doc){
            try{
              if(!doc||doc.__rmKbDoc) return;
              doc.__rmKbDoc=1;
              doc.addEventListener('focusin', function(){ pulse(); setTimeout(pulse,200); }, true);
            }catch(err){}
          }
          bindDoc(document);
        })();
        """.trimIndent()
    }
}
