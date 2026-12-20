package com.robinrehbein.beveldevil

import android.content.Context
import android.graphics.Rect
import android.os.Bundle
import android.view.MotionEvent
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityManager
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityNodeProvider
import com.robinrehbein.beveldevil.game.Card
import com.robinrehbein.beveldevil.game.Game
import com.robinrehbein.beveldevil.game.GameMode
import com.robinrehbein.beveldevil.game.Hit
import com.robinrehbein.beveldevil.game.Intro
import com.robinrehbein.beveldevil.game.Levels
import com.robinrehbein.beveldevil.game.Screen
import com.robinrehbein.beveldevil.game.T
import com.robinrehbein.beveldevil.game.Txt
import com.robinrehbein.beveldevil.game.Ui
import com.robinrehbein.beveldevil.game.Worlds
import com.robinrehbein.beveldevil.render.Layout

internal sealed interface NodeAction {
    data class StageTap(val x: Float, val y: Float) : NodeAction
    data object HudPause : NodeAction
    data object Privacy : NodeAction
}

internal data class A11yNode(
    val id: Int,
    val label: String,
    val boundsPx: Rect,
    val selected: Boolean = false,
    val enabled: Boolean = true,
    val action: NodeAction,
)

/** Zero-dependency framework [AccessibilityNodeProvider] exposing virtual buttons for TalkBack over [GameView]. */
internal class GameA11y(
    private val view: GameView,
    private val game: Game,
    private val layout: Layout,
    private val lock: Any,
    private val onAction: (NodeAction) -> Unit,
) : AccessibilityNodeProvider() {
    private val am = view.context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
    private var hoveredId = INVALID_ID
    private var focusedId = INVALID_ID
    private val loc = IntArray(2)

    private fun stageRect(h: Hit, s: Screen): Rect {
        val ox = layout.stageX(s)
        val oy = layout.stageY(s)
        val sc = layout.sc
        return Rect((ox + h.x) * sc, (oy + h.y) * sc, (ox + h.x + h.w) * sc, (oy + h.y + h.h) * sc)
    }

    private fun logicalRect(h: Hit): Rect {
        val sc = layout.sc
        return Rect(h.x * sc, h.y * sc, (h.x + h.w) * sc, (h.y + h.h) * sc)
    }

    private fun stageAction(h: Hit) = NodeAction.StageTap(h.x + h.w / 2f, h.y + h.h / 2f)

    internal fun nodes(): List<A11yNode> = synchronized(lock) {
        val s = game.screen
        val out = ArrayList<A11yNode>()
        var nextId = 1
        fun addStage(h: Hit, label: String, selected: Boolean = false, enabled: Boolean = true, action: NodeAction = stageAction(h)) {
            out += A11yNode(nextId++, label, stageRect(h, s), selected = selected, enabled = enabled, action = action)
        }
        when (s) {
            Screen.TITLE -> {
                val locked = T(" (locked)", " (gesperrt)").toString()
                addStage(Ui.titlePlay, Txt.play.toString())
                addStage(Ui.titleAlbum, Txt.album.toString())
                addStage(Ui.titleEndless, Txt.endless.toString() + if (game.endlessUnlocked) "" else locked, enabled = game.endlessUnlocked)
                addStage(Ui.titleDaily, Txt.daily.toString() + if (game.endlessUnlocked) "" else locked, enabled = game.endlessUnlocked)
                addStage(Ui.titleStory, Txt.story.toString())
                addStage(Ui.gear, Txt.settings.toString())
                addStage(Ui.sound, (if (game.soundOn) Txt.soundOn else Txt.soundOff).toString())
                if (game.noAdsOffered) addStage(Ui.noAdsTitle, Txt.noAds.toString())
            }
            Screen.SELECT -> {
                addStage(Ui.back, T("Back", "Zurück").toString())
                addStage(Ui.selectAlbum, Txt.album.toString())
                val n = Worlds.all.size
                for (i in 0 until n) {
                    val w = Worlds.all[i]
                    val label = "${Txt.worldNo.toString().replace("%d", w.number.toString())} ${w.name}"
                    addStage(Ui.worldTab(i, n), label, selected = w === game.selWorld, enabled = game.worldOpen(w))
                }
                if (game.pages() > 1) {
                    addStage(Ui.pagePrev, T("Previous page", "Vorherige Seite").toString())
                    addStage(Ui.pageNext, T("Next page", "Nächste Seite").toString())
                }
                for (slot in 0 until Ui.PAGE) {
                    val idx = game.selLevel(slot)
                    if (idx < 0) continue
                    val label = "${Worlds.label(idx)} ${Levels.all[idx].name}"
                    addStage(Ui.levelTile(slot), label, enabled = idx < game.unlocked())
                }
            }
            Screen.ALBUM -> {
                val sel = game.albumSelection
                if (sel >= 0) {
                    val card = Card.entries[sel]
                    addStage(Ui.back, T("Close", "Schließen").toString())
                    addStage(Hit(42, 24, 172, 82), "${card.title}: ${card.how}")
                    addStage(Ui.albumCardPrev, T("Previous card", "Vorherige Karte").toString())
                    addStage(Ui.albumCardNext, T("Next card", "Nächste Karte").toString())
                } else {
                    addStage(Ui.back, T("Back", "Zurück").toString())
                    if (game.albumPages() > 1) {
                        addStage(Ui.pagePrev, T("Previous page", "Vorherige Seite").toString())
                        addStage(Ui.pageNext, T("Next page", "Nächste Seite").toString())
                    }
                    val first = game.albumPage * Ui.ALBUM_PAGE
                    for (i in first until minOf(Card.entries.size, first + Ui.ALBUM_PAGE)) {
                        val card = Card.entries[i]
                        if (game.cardFound(card)) addStage(Ui.albumCard(i), card.title.toString())
                    }
                }
            }
            Screen.PAUSE -> {
                val resumeHit = if (game.pauseSwapped) Ui.pauseLevels else Ui.pauseResume
                val exitHit = if (game.pauseSwapped) Ui.pauseResume else Ui.pauseLevels
                addStage(resumeHit, Txt.resume.toString())
                addStage(Ui.pauseRestart, Txt.restart.toString())
                addStage(exitHit, (if (game.mode == GameMode.ENDLESS) Txt.toTitle else Txt.levels).toString())
                addStage(Ui.pauseSettings, Txt.settings.toString())
                if (game.skipOffered) addStage(Ui.pauseSkip, Txt.skipLevel.toString())
            }
            Screen.CLEAR -> addStage(Ui.clearNext, Txt.next.toString())
            Screen.END -> addStage(Ui.endTitle, (if (game.endAge >= Intro.endDuration) Txt.toTitle else Txt.tapContinue).toString())
            Screen.ENDLESS_OVER -> {
                if (game.endlessContinueOffered) addStage(Ui.endlessContinue, Txt.continueRun.toString())
                addStage(Ui.endlessAgain, Txt.again.toString())
                addStage(Ui.endlessTitle, Txt.toTitle.toString())
            }
            Screen.SETTINGS -> {
                addStage(Ui.back, T("Back", "Zurück").toString())
                val labels = listOf(Txt.controls, Txt.btnSize, Txt.haptics, Txt.sound, Txt.music, Txt.leftHanded, Txt.tilt)
                val opts = listOf(
                    listOf(Txt.schemeButtons, Txt.schemeStick),
                    listOf(T("S", "S"), T("M", "M"), T("L", "L")),
                    listOf(Txt.on, Txt.off),
                    listOf(Txt.on, Txt.off),
                    listOf(Txt.on, Txt.off),
                    listOf(Txt.on, Txt.off),
                    listOf(Txt.on, Txt.off),
                )
                for (row in 0 until Ui.SET_ROWS) {
                    val count = opts[row].size
                    for (i in 0 until count) {
                        addStage(Ui.setOpt(row, i, count), "${labels[row]}: ${opts[row][i]}", selected = game.optionOf(row) == i)
                    }
                }
                addStage(Ui.privacy, T("Privacy", "Datenschutz").toString(), action = NodeAction.Privacy)
                if (game.noAdsOffered) addStage(Ui.noAdsSettings, Txt.noAds.toString())
                if (game.adChoicesOffered) addStage(Ui.adChoices, Txt.adChoices.toString())
            }
            Screen.INTRO -> {
                addStage(Ui.introSkip, Txt.skip.toString())
                addStage(Hit(0, 20, Ui.W, Ui.H - 20), Txt.tapContinue.toString())
            }
            Screen.WORLD_INTRO -> addStage(Hit(0, 0, Ui.W, Ui.H), Txt.tapDescend.toString())
            Screen.ACT_INTRO -> addStage(Hit(0, 0, Ui.W, Ui.H), Txt.tapContinue.toString())
            Screen.PLAY -> if (!game.fakeShown) {
                out += A11yNode(nextId++, Txt.pause.toString(), logicalRect(layout.pause), action = NodeAction.HudPause)
            }
        }
        out
    }

    @Suppress("DEPRECATION")
    override fun createAccessibilityNodeInfo(virtualViewId: Int): AccessibilityNodeInfo? {
        if (virtualViewId == HOST_VIEW_ID) {
            val info = AccessibilityNodeInfo.obtain(view)
            view.onInitializeAccessibilityNodeInfo(info)
            info.className = GameView::class.java.name
            for (n in nodes()) info.addChild(view, n.id)
            return info
        }
        val n = nodes().firstOrNull { it.id == virtualViewId } ?: return null
        val info = AccessibilityNodeInfo.obtain(view, virtualViewId)
        info.setParent(view)
        info.setSource(view, virtualViewId)
        info.packageName = view.context.packageName
        info.className = "android.widget.Button"
        info.contentDescription = n.label
        info.text = n.label
        info.isClickable = true
        info.isEnabled = n.enabled
        info.isSelected = n.selected
        info.isVisibleToUser = true
        info.setBoundsInParent(n.boundsPx)
        view.getLocationOnScreen(loc)
        info.setBoundsInScreen(Rect(n.boundsPx.left + loc[0], n.boundsPx.top + loc[1], n.boundsPx.right + loc[0], n.boundsPx.bottom + loc[1]))
        info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_CLICK)
        if (focusedId == virtualViewId) {
            info.isAccessibilityFocused = true
            info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_CLEAR_ACCESSIBILITY_FOCUS)
        } else {
            info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_ACCESSIBILITY_FOCUS)
        }
        return info
    }

    override fun performAction(virtualViewId: Int, action: Int, arguments: Bundle?): Boolean {
        if (virtualViewId == HOST_VIEW_ID) return view.performAccessibilityAction(action, arguments)
        val node = nodes().firstOrNull { it.id == virtualViewId } ?: return false
        return when (action) {
            AccessibilityNodeInfo.ACTION_CLICK -> {
                onAction(node.action)
                notifyScreenChanged()
                true
            }
            AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS -> {
                if (focusedId == virtualViewId) return false
                focusedId = virtualViewId
                sendEvent(virtualViewId, AccessibilityEvent.TYPE_VIEW_ACCESSIBILITY_FOCUSED)
                true
            }
            AccessibilityNodeInfo.ACTION_CLEAR_ACCESSIBILITY_FOCUS -> {
                if (focusedId != virtualViewId) return false
                focusedId = INVALID_ID
                sendEvent(virtualViewId, AccessibilityEvent.TYPE_VIEW_ACCESSIBILITY_FOCUS_CLEARED)
                true
            }
            else -> false
        }
    }

    fun dispatchHover(e: MotionEvent): Boolean {
        if (am?.isTouchExplorationEnabled != true) return false
        val x = e.x.toInt()
        val y = e.y.toInt()
        val hit = nodes().firstOrNull { it.boundsPx.contains(x, y) }?.id ?: INVALID_ID
        if (e.actionMasked == MotionEvent.ACTION_HOVER_EXIT) {
            if (hoveredId != INVALID_ID) {
                val prev = hoveredId
                hoveredId = INVALID_ID
                sendEvent(prev, AccessibilityEvent.TYPE_VIEW_HOVER_EXIT)
            }
            return true
        }
        if (hit != hoveredId) {
            val prev = hoveredId
            hoveredId = hit
            if (prev != INVALID_ID) sendEvent(prev, AccessibilityEvent.TYPE_VIEW_HOVER_EXIT)
            if (hit != INVALID_ID) sendEvent(hit, AccessibilityEvent.TYPE_VIEW_HOVER_ENTER)
        }
        return hit != INVALID_ID
    }

    fun notifyScreenChanged() {
        hoveredId = INVALID_ID
        focusedId = INVALID_ID
        if (am?.isEnabled == true) {
            view.sendAccessibilityEvent(AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED)
        }
    }

    @Suppress("DEPRECATION")
    private fun sendEvent(virtualViewId: Int, eventType: Int) {
        if (am?.isEnabled != true) return
        val parent = view.parent ?: return
        val e = AccessibilityEvent.obtain(eventType)
        e.setSource(view, virtualViewId)
        e.packageName = view.context.packageName
        e.className = "android.widget.Button"
        nodes().firstOrNull { it.id == virtualViewId }?.let { e.text.add(it.label) }
        parent.requestSendAccessibilityEvent(view, e)
    }

    private companion object {
        const val INVALID_ID = -1
    }
}
