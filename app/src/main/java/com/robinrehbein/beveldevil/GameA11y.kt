package com.robinrehbein.beveldevil

import android.content.Context
import android.graphics.Rect
import android.os.Bundle
import android.view.MotionEvent
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityManager
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityNodeProvider
import com.robinrehbein.beveldevil.game.Achievement
import com.robinrehbein.beveldevil.game.Card
import com.robinrehbein.beveldevil.game.DailyShare
import com.robinrehbein.beveldevil.game.EndlessRun
import com.robinrehbein.beveldevil.game.Game
import com.robinrehbein.beveldevil.game.GameMode
import com.robinrehbein.beveldevil.game.Hit
import com.robinrehbein.beveldevil.game.Intro
import com.robinrehbein.beveldevil.game.Levels
import com.robinrehbein.beveldevil.game.Screen
import com.robinrehbein.beveldevil.game.T
import com.robinrehbein.beveldevil.game.Tickets
import com.robinrehbein.beveldevil.game.Txt
import com.robinrehbein.beveldevil.game.Ui
import com.robinrehbein.beveldevil.game.Worlds
import com.robinrehbein.beveldevil.render.Layout

internal sealed interface NodeAction {
    data class StageTap(val x: Float, val y: Float) : NodeAction
    data object HudPause : NodeAction
    data object TiltLeft : NodeAction
    data object TiltCenter : NodeAction
    data object TiltRight : NodeAction
    data object Shake : NodeAction
    data object Privacy : NodeAction
}

internal data class A11yNode(
    val id: Int,
    val label: String,
    val boundsPx: Rect,
    val selected: Boolean = false,
    val enabled: Boolean = true,
    /** What a click does; null for plain text. */
    val action: NodeAction?,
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
    private var lastKey = 0L
    private var lastScreen: Screen? = null
    private var lastZoom = false
    private var announced: Achievement? = null
    private val loc = IntArray(2)

    private fun vid(s: Screen, slot: Int) = (s.ordinal shl 8) or slot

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

    /** Lightweight structural key; changes when screen, modal, page, ad-gate flags, or layout transform change. */
    internal fun stateKey(): Long = synchronized(lock) {
        var k = game.screen.ordinal.toLong()
        fun mix(v: Int) { k = k * 31L + v }
        mix(game.albumSelection + 1)
        mix(game.selWorld.number)
        mix(game.selPage)
        mix(game.albumPage)
        mix(if (game.tickets.shown) game.tickets.page + 1 else 0)
        mix(game.tickets.toastOn(game.screen)?.ordinal ?: -1)
        mix(if (game.fakeShown) 1 else 0)
        mix(if (game.endAge >= Intro.endDuration) 1 else 0)
        mix(if (game.worldAge > 0.4f) 1 else 0)
        mix(if (game.actAge > 0.4f) 1 else 0)
        mix(if (game.soundOn) 1 else 0)
        mix(game.introPage)
        mix(if (game.pauseSwapped) 1 else 0)
        mix(if (game.endlessUnlocked) 1 else 0)
        if (game.screen == Screen.SETTINGS) {
            for (row in 0 until Ui.SET_ROWS) mix(game.optionOf(row))
        }
        if (game.screen == Screen.PLAY) {
            mix(if (layout.controls.motionButtons) 1 else 0)
            mix(layout.controls.tiltLatch + 1)
            mix(if (game.world?.level?.usesTilt == true) 1 else 0)
            mix(if (game.world?.level?.usesShake == true) 1 else 0)
        }
        mix(if (game.skipOffered) 1 else 0)
        mix(if (game.skipReady) 1 else 0)
        mix(if (game.endlessContinueOffered) 1 else 0)
        mix(if (game.endlessContinueReady) 1 else 0)
        mix(if (game.noAdsOffered) 1 else 0)
        mix(if (game.adChoicesOffered) 1 else 0)
        mix(if (game.adsRemoved) 1 else 0)
        mix(layout.sc)
        mix(layout.sx)
        mix(layout.sy)
        k
    }

    /** Returns 0 if unchanged, 1 if changed, or 2 if changed with focus reset. */
    internal fun pollChange(): Int = synchronized(lock) {
        val key = stateKey()
        val s = game.screen
        val zoom = s == Screen.ALBUM && game.albumSelection >= 0
        val changed = key != lastKey
        val reset = s != lastScreen || zoom != lastZoom
        if (changed) {
            lastKey = key
            lastScreen = s
            lastZoom = zoom
        }
        if (!changed) 0 else if (reset) 2 else 1
    }

    /** The run on the clear screen or the final card: its time and the best. */
    private fun spokenRun(): String {
        val best = if (game.clearTimeGain > 0) Txt.newBestTime.toString() else "${Txt.bestTime} ${Txt.spokenTime(game.clearBestTime)}"
        return "${Txt.time} ${Txt.spokenTime(game.clearTime)}. $best."
    }

    /** Mephi's time and how the run did against it. */
    private fun spokenTarget(): String {
        val verdict = when {
            game.clearTargetBeaten -> Txt.mephiBeaten.toString()
            game.clearTime == game.clearTarget -> Txt.mephiTie.toString().removeSuffix(".")
            else -> "+${Txt.spokenTime(game.clearTime - game.clearTarget)}"
        }
        return "${Txt.mephiTime} ${Txt.spokenTime(game.clearTarget)}, $verdict."
    }

    internal fun nodes(): List<A11yNode> = synchronized(lock) {
        val s = game.screen
        val out = ArrayList<A11yNode>()
        fun addStage(slot: Int, h: Hit, label: String, selected: Boolean = false, enabled: Boolean = true, action: NodeAction = stageAction(h)) {
            out += A11yNode(vid(s, slot), label, stageRect(h, s), selected = selected, enabled = enabled, action = action)
        }
        game.tickets.toastOn(s)?.let {
            out += A11yNode(vid(s, TOAST_SLOT), "${Tickets.TOAST}: ${it.title}", stageRect(Tickets.toastBox, s), action = null)
        }
        when (s) {
            Screen.TITLE -> {
                val locked = T(" (locked)", " (gesperrt)").toString()
                addStage(1, Ui.titlePlay, Txt.play.toString())
                addStage(2, Ui.titleAlbum, Txt.album.toString())
                addStage(3, Ui.titleEndless, Txt.endless.toString() + if (game.endlessUnlocked) "" else locked, enabled = game.endlessUnlocked)
                val days = game.dayStreak(EndlessRun.dailyDateKey())
                val daysLabel = if (game.endlessUnlocked && days > 0) ", ${DailyShare.dayLine(days)}" else ""
                addStage(4, Ui.titleDaily, Txt.daily.toString() + daysLabel + if (game.endlessUnlocked) "" else locked, enabled = game.endlessUnlocked)
                addStage(5, Ui.titleStory, Txt.story.toString())
                addStage(6, Ui.gear, Txt.settings.toString())
                addStage(7, Ui.sound, (if (game.soundOn) Txt.soundOn else Txt.soundOff).toString())
                if (game.noAdsOffered) addStage(8, Ui.noAdsTitle, Txt.noAds.toString())
            }
            Screen.SELECT -> {
                addStage(1, Ui.back, T("Back", "Zurück").toString())
                addStage(2, Ui.selectAlbum, Txt.album.toString())
                val pages = game.pages()
                if (pages > 1) {
                    addStage(3, Ui.pagePrev, T("Previous page", "Vorherige Seite").toString(), enabled = game.selPage > 0)
                    addStage(4, Ui.pageNext, T("Next page", "Nächste Seite").toString(), enabled = game.selPage < pages - 1)
                }
                val n = Worlds.all.size
                for (i in 0 until n) {
                    val w = Worlds.all[i]
                    val label = "${Txt.worldNo.toString().replace("%d", w.number.toString())} ${w.name}"
                    addStage(10 + i, Ui.worldTab(i, n), label, selected = w === game.selWorld, enabled = game.worldOpen(w))
                }
                for (slot in 0 until Ui.PAGE) {
                    val idx = game.selLevel(slot)
                    if (idx < 0) continue
                    val label = "${Worlds.label(idx)} ${Levels.all[idx].name}" + if (idx < game.unlocked() && game.mephiBeaten(idx)) ", ${Txt.mephiTime} ${Txt.mephiBeaten}" else ""
                    addStage(20 + slot, Ui.levelTile(slot), label, enabled = idx < game.unlocked())
                }
            }
            Screen.ALBUM -> {
                val sel = game.albumSelection
                if (sel >= 0) {
                    val card = Card.entries[sel]
                    val foundCount = Card.entries.count { game.cardFound(it) }
                    addStage(128, Ui.back, T("Close", "Schließen").toString())
                    addStage(129, Hit(38, 15, 206, 92), "${card.title}: ${card.how}")
                    if (foundCount > 1) {
                        addStage(130, Ui.albumCardPrev, T("Previous card", "Vorherige Karte").toString())
                        addStage(131, Ui.albumCardNext, T("Next card", "Nächste Karte").toString())
                    }
                } else if (game.tickets.shown) {
                    val tickets = game.tickets
                    addStage(1, Ui.back, T("Back", "Zurück").toString())
                    addStage(4, Ui.albumTickets, Tickets.CARDS.toString())
                    addStage(2, Ui.pagePrev, T("Previous page", "Vorherige Seite").toString(), enabled = tickets.page > 0)
                    addStage(3, Ui.pageNext, T("Next page", "Nächste Seite").toString(), enabled = tickets.page < tickets.pages - 1)
                    for (a in Achievement.entries) if (a.ordinal / Tickets.PAGE == tickets.page) {
                        val state = when {
                            tickets.isClosed(a) -> Tickets.CLOSED.toString()
                            a.goal > 1 -> "${Tickets.OPEN}, ${tickets.count(a)} ${T("of", "von")} ${a.goal}"
                            else -> Tickets.OPEN.toString()
                        }
                        val h = Tickets.row(a.ordinal)
                        out += A11yNode(vid(s, 140 + a.ordinal), "${tickets.title(a)}: ${tickets.how(a)} $state", stageRect(h, s), action = null)
                    }
                } else {
                    addStage(1, Ui.back, T("Back", "Zurück").toString())
                    addStage(4, Ui.albumTickets, Tickets.TITLE.toString())
                    val pages = game.albumPages()
                    if (pages > 1) {
                        addStage(2, Ui.pagePrev, T("Previous page", "Vorherige Seite").toString(), enabled = game.albumPage > 0)
                        addStage(3, Ui.pageNext, T("Next page", "Nächste Seite").toString(), enabled = game.albumPage < pages - 1)
                    }
                    val first = game.albumPage * Ui.ALBUM_PAGE
                    for (i in first until minOf(Card.entries.size, first + Ui.ALBUM_PAGE)) {
                        val card = Card.entries[i]
                        if (game.cardFound(card)) addStage(10 + i, Ui.albumCard(i), card.title.toString())
                    }
                }
            }
            Screen.PAUSE -> {
                val resumeHit = if (game.pauseSwapped) Ui.pauseLevels else Ui.pauseResume
                val exitHit = if (game.pauseSwapped) Ui.pauseResume else Ui.pauseLevels
                val target = game.pauseTarget
                if (target > 0) {
                    val best = if (game.pauseBest > 0) "${Txt.bestTime} ${Txt.spokenTime(game.pauseBest)}. " else ""
                    val beaten = if (game.mephiBeaten(game.levelIndex)) ", ${Txt.mephiBeaten}" else ""
                    out += A11yNode(vid(s, 6), "$best${Txt.mephiTime} ${Txt.spokenTime(target)}$beaten.", stageRect(Hit(28, 39, 200, 10), s), action = null)
                }
                addStage(1, resumeHit, Txt.resume.toString())
                addStage(2, Ui.pauseRestart, Txt.restart.toString())
                addStage(3, exitHit, (if (game.mode == GameMode.ENDLESS) Txt.toTitle else Txt.levels).toString())
                addStage(4, Ui.pauseSettings, Txt.settings.toString())
                if (game.skipOffered) {
                    val skipLabel = when {
                        !game.skipNeedsAd -> Txt.skipLevel
                        game.skipReady -> Txt.skipAd
                        else -> Txt.adLoading
                    }
                    addStage(5, Ui.pauseSkip, skipLabel.toString(), enabled = game.skipReady)
                }
            }
            Screen.CLEAR -> {
                if (game.clearTime > 0) {
                    out += A11yNode(vid(s, 2), "${Txt.cleared} ${spokenRun()}", stageRect(Hit(28, 12, 200, 38), s), action = null)
                    if (game.clearTarget > 0) out += A11yNode(vid(s, 3), spokenTarget(), stageRect(Hit(28, 97, 200, 12), s), action = null)
                }
                addStage(1, Ui.clearNext, Txt.next.toString())
            }
            Screen.END -> {
                if (game.endAge < Intro.endDuration) {
                    out += A11yNode(vid(s, 1), Txt.tapContinue.toString(), Rect(0, 0, layout.w, layout.h), action = stageAction(Hit(0, 0, Ui.W, Ui.H)))
                } else {
                    if (game.clearTime > 0) {
                        out += A11yNode(vid(s, 3), "${Txt.endTitle} ${spokenRun()}", stageRect(Hit(28, 12, 80, 58), s), action = null)
                        if (game.clearTarget > 0) out += A11yNode(vid(s, 4), spokenTarget(), stageRect(Hit(148, 48, 80, 22), s), action = null)
                    }
                    addStage(2, Ui.endTitle, Txt.toTitle.toString())
                }
            }
            Screen.ENDLESS_OVER -> {
                if (game.endlessContinueOffered) {
                    val contLabel = when {
                        !game.endlessContinueNeedsAd -> Txt.continueRun
                        game.endlessContinueReady -> Txt.continueAd
                        else -> Txt.adLoading
                    }
                    addStage(1, Ui.endlessContinue, contLabel.toString(), enabled = game.endlessContinueReady)
                }
                addStage(2, Ui.endlessAgain, Txt.again.toString())
                addStage(3, Ui.endlessTitle, Txt.toTitle.toString())
                val run = game.endless
                if (run?.isDaily == true) {
                    val days = game.dayStreak(run.dateKey)
                    addStage(4, game.shareHit, Txt.share.toString() + if (days > 0) ", ${DailyShare.dayLine(days)}" else "")
                }
            }
            Screen.SETTINGS -> {
                addStage(1, Ui.back, T("Back", "Zurück").toString())
                addStage(2, Ui.privacy, T("Privacy", "Datenschutz").toString(), action = NodeAction.Privacy)
                if (game.noAdsOffered) addStage(3, Ui.noAdsSettings, Txt.noAds.toString())
                if (game.adChoicesOffered) addStage(4, Ui.adChoices, Txt.adChoices.toString())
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
                        addStage(16 + row * 4 + i, Ui.setOpt(row, i, count), "${labels[row]}: ${opts[row][i]}", selected = game.optionOf(row) == i)
                    }
                }
            }
            Screen.INTRO -> {
                addStage(1, Ui.introSkip, Txt.skip.toString())
                addStage(2, Hit(0, 20, Ui.W, Ui.H - 20), Txt.tapContinue.toString())
            }
            Screen.WORLD_INTRO -> out += A11yNode(vid(s, 1), Txt.tapDescend.toString(), Rect(0, 0, layout.w, layout.h), enabled = game.worldAge > 0.4f, action = stageAction(Hit(0, 0, Ui.W, Ui.H)))
            Screen.ACT_INTRO -> out += A11yNode(vid(s, 1), Txt.tapContinue.toString(), Rect(0, 0, layout.w, layout.h), enabled = game.actAge > 0.4f, action = stageAction(Hit(0, 0, Ui.W, Ui.H)))
            Screen.PLAY -> if (!game.fakeShown) {
                out += A11yNode(vid(s, 1), Txt.pause.toString(), logicalRect(layout.pause), action = NodeAction.HudPause)
                val level = game.world?.level
                if (layout.controls.motionButtons && level != null) {
                    val latch = layout.controls.tiltLatch
                    if (level.usesTilt) {
                        out += A11yNode(vid(s, 2), T("Tilt left", "Links neigen").toString(), logicalRect(layout.tiltL), selected = latch == -1, action = NodeAction.TiltLeft)
                        out += A11yNode(vid(s, 3), T("Level tilt", "Neigung neutral").toString(), logicalRect(layout.tiltVial), selected = latch == 0, action = NodeAction.TiltCenter)
                        out += A11yNode(vid(s, 4), T("Tilt right", "Rechts neigen").toString(), logicalRect(layout.tiltR), selected = latch == 1, action = NodeAction.TiltRight)
                    }
                    if (level.usesShake) {
                        out += A11yNode(vid(s, 5), T("Shake", "Schütteln").toString(), logicalRect(layout.shakeHit(level.usesTilt)), action = NodeAction.Shake)
                    }
                }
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
        info.className = if (n.action != null) "android.widget.Button" else "android.widget.TextView"
        info.contentDescription = n.label
        info.text = n.label
        info.isClickable = n.enabled && n.action != null
        info.isEnabled = n.enabled
        info.isSelected = n.selected
        info.isVisibleToUser = true
        info.setBoundsInParent(n.boundsPx)
        view.getLocationOnScreen(loc)
        info.setBoundsInScreen(Rect(n.boundsPx.left + loc[0], n.boundsPx.top + loc[1], n.boundsPx.right + loc[0], n.boundsPx.bottom + loc[1]))
        if (info.isClickable) info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_CLICK)
        if (focusedId == virtualViewId) {
            info.isAccessibilityFocused = true
            info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_CLEAR_ACCESSIBILITY_FOCUS)
        } else {
            info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_ACCESSIBILITY_FOCUS)
        }
        return info
    }

    override fun findFocus(focus: Int): AccessibilityNodeInfo? =
        if (focus == AccessibilityNodeInfo.FOCUS_ACCESSIBILITY && focusedId != INVALID_ID) {
            createAccessibilityNodeInfo(focusedId)
        } else null

    override fun performAction(virtualViewId: Int, action: Int, arguments: Bundle?): Boolean {
        if (virtualViewId == HOST_VIEW_ID) return view.performAccessibilityAction(action, arguments)
        val node = nodes().firstOrNull { it.id == virtualViewId } ?: return false
        return when (action) {
            AccessibilityNodeInfo.ACTION_CLICK -> {
                val clicked = node.action
                if (!node.enabled || clicked == null) return false
                val clickedLabel = node.label
                val beforeScreen: Screen
                val beforeZoom: Boolean
                synchronized(lock) {
                    beforeScreen = game.screen
                    beforeZoom = beforeScreen == Screen.ALBUM && game.albumSelection >= 0
                }
                onAction(clicked)
                val afterScreen: Screen
                val afterZoom: Boolean
                synchronized(lock) {
                    afterScreen = game.screen
                    afterZoom = afterScreen == Screen.ALBUM && game.albumSelection >= 0
                    lastKey = stateKey()
                    lastScreen = afterScreen
                    lastZoom = afterZoom
                }
                sendEvent(virtualViewId, AccessibilityEvent.TYPE_VIEW_CLICKED, clickedLabel)
                notifyContentChanged(resetFocus = afterScreen != beforeScreen || afterZoom != beforeZoom)
                true
            }
            AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS -> {
                if (focusedId == virtualViewId) return false
                val prev = focusedId
                focusedId = virtualViewId
                if (prev != INVALID_ID) sendEvent(prev, AccessibilityEvent.TYPE_VIEW_ACCESSIBILITY_FOCUS_CLEARED)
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
        if (e.actionMasked == MotionEvent.ACTION_HOVER_EXIT) {
            val prev = hoveredId
            hoveredId = INVALID_ID
            if (prev != INVALID_ID) sendEvent(prev, AccessibilityEvent.TYPE_VIEW_HOVER_EXIT)
            return prev != INVALID_ID
        }
        val x = e.x.toInt()
        val y = e.y.toInt()
        val hit = nodes().firstOrNull { it.boundsPx.contains(x, y) }?.id ?: INVALID_ID
        if (hit != hoveredId) {
            val prev = hoveredId
            hoveredId = hit
            if (prev != INVALID_ID) sendEvent(prev, AccessibilityEvent.TYPE_VIEW_HOVER_EXIT)
            if (hit != INVALID_ID) sendEvent(hit, AccessibilityEvent.TYPE_VIEW_HOVER_ENTER)
        }
        return hit != INVALID_ID
    }

    fun notifyContentChanged(resetFocus: Boolean) {
        if (resetFocus) {
            hoveredId = INVALID_ID
            focusedId = INVALID_ID
        } else {
            val live = nodes()
            if (focusedId != INVALID_ID && live.none { it.id == focusedId }) focusedId = INVALID_ID
            if (hoveredId != INVALID_ID && live.none { it.id == hoveredId }) hoveredId = INVALID_ID
        }
        // the toast is gone again before anyone could explore to it, so it is also spoken
        val toast = synchronized(lock) { game.tickets.toastOn(game.screen) }
        val speak = toast != null && toast != announced
        announced = toast
        if (am?.isEnabled == true) {
            view.sendAccessibilityEvent(AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED)
            @Suppress("DEPRECATION")
            if (speak) view.announceForAccessibility("${Tickets.TOAST}: ${toast?.title}")
        }
    }

    @Suppress("DEPRECATION")
    private fun sendEvent(virtualViewId: Int, eventType: Int, label: String? = null) {
        if (am?.isEnabled != true) return
        val parent = view.parent ?: return
        val e = AccessibilityEvent.obtain(eventType)
        e.setSource(view, virtualViewId)
        e.packageName = view.context.packageName
        e.className = "android.widget.Button"
        val text = label ?: nodes().firstOrNull { it.id == virtualViewId }?.label
        if (text != null) e.text.add(text)
        parent.requestSendAccessibilityEvent(view, e)
    }

    private companion object {
        const val INVALID_ID = -1
        const val TOAST_SLOT = 250
    }
}
