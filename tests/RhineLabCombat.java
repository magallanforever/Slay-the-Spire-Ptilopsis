package Ptilopsis.threads;

import Ptilopsis.patches.ThreadOrbPatches;
import com.evacipated.cardcrawl.modthespire.lib.SpireField;
import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.actions.GameActionManager;
import com.megacrit.cardcrawl.actions.common.DrawCardAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.cards.CardGroup;
import com.megacrit.cardcrawl.cards.CardQueueItem;
import com.megacrit.cardcrawl.cards.DamageInfo;
import com.megacrit.cardcrawl.cards.SoulGroup;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.helpers.Hitbox;
import com.megacrit.cardcrawl.monsters.AbstractMonster;
import com.megacrit.cardcrawl.monsters.MonsterGroup;
import com.megacrit.cardcrawl.monsters.exordium.JawWorm;
import com.megacrit.cardcrawl.orbs.EmptyOrbSlot;
import com.megacrit.cardcrawl.random.Random;
import com.megacrit.cardcrawl.stances.NeutralStance;
import com.megacrit.cardcrawl.vfx.TintEffect;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Shared native action and thread playback fixture for the Rhine Lab cards. */
abstract class RhineLabCombat implements AutoCloseable {
    private final AbstractPlayer savedPlayer = AbstractDungeon.player;
    private final GameActionManager savedActions = AbstractDungeon.actionManager;
    private final MonsterGroup savedMonsters = AbstractDungeon.getMonsters();
    private final SoulGroup savedSouls = AbstractDungeon.getCurrRoom().souls;
    private final Random savedRng = AbstractDungeon.cardRandomRng;
    private final List<AbstractCard> savedDraws = new ArrayList<>(DrawCardAction.drawnCards);
    private final SpireField<Set<ThreadCardPlayback>> origin = ThreadCardPlayback.Origin.ancestors;

    static final int HEALTH = 200;
    static final long RANDOM_SEED = 23L;

    final ProbePlayer player;
    final ThreadNetwork network;

    RhineLabCombat() throws Exception {
        this.player = ThreadCombatTest.bare(ProbePlayer.class);
        this.player.isPlayer = true;
        this.player.currentHealth = this.player.maxHealth = 100;
        this.player.hb = new Hitbox(10, 10);
        this.player.powers = new ArrayList<>();
        this.player.relics = new ArrayList<>();
        this.player.blights = new ArrayList<>();
        this.player.orbs = new ArrayList<>();
        this.player.hand = new CardGroup(CardGroup.CardGroupType.HAND) {
            @Override public void refreshHandLayout() { }
        };
        this.player.drawPile = new CardGroup(CardGroup.CardGroupType.DRAW_PILE);
        this.player.discardPile = new CardGroup(CardGroup.CardGroupType.DISCARD_PILE);
        this.player.stance = new NeutralStance();
        this.network = ThreadNetwork.forPlayer(this.player);
        AbstractDungeon.getCurrRoom().souls = new SoulGroup();
        AbstractDungeon.player = this.player;
        ThreadCardPlayback.Origin.ancestors = ThreadCombatTest.playbackOriginField();
    }

    @Override
    public void close() {
        ThreadCardPlayback.Origin.ancestors = origin;
        AbstractDungeon.cardRandomRng = savedRng;
        AbstractDungeon.getCurrRoom().monsters = savedMonsters;
        AbstractDungeon.getCurrRoom().souls = savedSouls;
        AbstractDungeon.actionManager = savedActions;
        AbstractDungeon.player = savedPlayer;
        DrawCardAction.drawnCards.clear();
        DrawCardAction.drawnCards.addAll(savedDraws);
    }

    void reset(int slots, AbstractMonster... enemies) {
        AbstractDungeon.actionManager = new GameActionManager();
        AbstractDungeon.getCurrRoom().monsters = new MonsterGroup(enemies);
        AbstractDungeon.cardRandomRng = new Random(RANDOM_SEED);
        this.player.powers.clear();
        this.player.energyGained = 0;
        this.player.endTurnQueued = false;
        this.player.isEndingTurn = false;
        this.player.hand.clear();
        this.player.drawPile.clear();
        this.player.discardPile.clear();
        this.player.orbs.clear();
        this.player.maxOrbs = slots;
        for (int i = 0; i < slots; i++) {
            this.player.orbs.add(new EmptyOrbSlot());
        }
    }

    void play(AbstractCard card, AbstractMonster target) {
        ThreadOrbPatches.PlayCard.Prefix(this.player, card);
        card.calculateCardDamage(target);
        this.player.cardInUse = card;
        card.use(this.player, target);
    }

    void drainActions() {
        // Keep cardInUse until the card's commands resolve, so reentry checks see its ancestors.
        int budget = 600;
        while (!actions().actions.isEmpty()) {
            AbstractGameAction action = actions().actions.remove(0);
            while (!action.isDone) {
                check(budget-- > 0, "native action terminates: " + action.getClass().getSimpleName());
                action.update();
            }
        }
        this.player.cardInUse = null;
    }

    void drain() {
        drainActions();
        int budget = 100;
        while (!actions().cardQueue.isEmpty()) {
            check(budget-- > 0, "thread playback terminates");
            CardQueueItem item = actions().cardQueue.remove(0);
            item.card.isInAutoplay = item.autoplayCard;
            AbstractMonster target = item.randomTarget
                    ? AbstractDungeon.getMonsters().getRandomMonster(null, true, AbstractDungeon.cardRandomRng)
                    : item.monster;
            play(item.card, target);
            drainActions();
        }
    }

    static GameActionManager actions() {
        return AbstractDungeon.actionManager;
    }

    static final class ProbePlayer extends ThreadCombatTest.ProbeOrbPlayer {
        int energyGained;
        @Override public void gainEnergy(int amount) { this.energyGained += amount; }
        @Override public void draw() {
            draw(1);
            onCardDrawOrDiscard();
        }
    }

    static ProbeEnemy enemy(boolean alive) throws Exception {
        ProbeEnemy enemy = ThreadCombatTest.bare(ProbeEnemy.class);
        enemy.name = "Probe";
        enemy.maxHealth = HEALTH;
        enemy.currentHealth = alive ? HEALTH : 0;
        enemy.halfDead = !alive;
        enemy.powers = new ArrayList<>();
        enemy.hb = new Hitbox(10, 10);
        enemy.tint = new TintEffect();
        return enemy;
    }

    static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    static final class ProbeEnemy extends JawWorm {
        int hits;

        private ProbeEnemy() { super(0, 0); }
        @Override public void applyPowers() { }
        @Override public void damage(DamageInfo info) {
            this.hits++;
            this.currentHealth -= info.output;
        }
    }
}
