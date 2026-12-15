package Ptilopsis.cards;

import Ptilopsis.actions.SelectHandCardsAction;
import Ptilopsis.powers.BigConstantPower;
import Ptilopsis.powers.MasterTheoremPower;
import Ptilopsis.threads.ThreadCombatTest.MockHandScreen;
import Ptilopsis.threads.ThreadCombatTest.ProbeBlockPlayer;
import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.actions.GameActionManager;
import com.megacrit.cardcrawl.actions.common.DamageAction;
import com.megacrit.cardcrawl.actions.common.DrawCardAction;
import com.megacrit.cardcrawl.actions.common.GainBlockAction;
import com.megacrit.cardcrawl.actions.common.PutOnDeckAction;
import com.megacrit.cardcrawl.actions.unique.DiscardPileToTopOfDeckAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.cards.CardGroup;
import com.megacrit.cardcrawl.cards.DamageInfo;
import com.megacrit.cardcrawl.cards.SoulGroup;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.helpers.Hitbox;
import com.megacrit.cardcrawl.monsters.AbstractMonster;
import com.megacrit.cardcrawl.monsters.MonsterGroup;
import com.megacrit.cardcrawl.monsters.exordium.JawWorm;
import com.megacrit.cardcrawl.powers.AbstractPower;
import com.megacrit.cardcrawl.powers.FocusPower;
import com.megacrit.cardcrawl.powers.StrengthPower;
import com.megacrit.cardcrawl.powers.VulnerablePower;
import com.megacrit.cardcrawl.powers.WeakPower;
import com.megacrit.cardcrawl.rooms.AbstractRoom;
import com.megacrit.cardcrawl.screens.select.GridCardSelectScreen;
import com.megacrit.cardcrawl.screens.select.HandCardSelectScreen;
import com.megacrit.cardcrawl.stances.NeutralStance;
import com.megacrit.cardcrawl.vfx.TintEffect;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;

import static Ptilopsis.threads.ThreadCombatTest.bare;

public final class DrawPileCardBatchTest {
    final ProbeBlockPlayer player = bare(ProbeBlockPlayer.class);
    private final ProbeEnemy target = enemy();
    private final ProbeEnemy other = enemy();
    private final MockHandScreen screen = bare(MockHandScreen.class);
    final List<AbstractGameAction> actions = AbstractDungeon.actionManager.actions;
    private int handRefreshes;

    private DrawPileCardBatchTest() throws InstantiationException {
        player.isPlayer = true;
        player.currentHealth = player.maxHealth = 100;
        player.hb = new Hitbox(10, 10);
        player.powers = new ArrayList<>();
        player.relics = new ArrayList<>();
        player.blights = new ArrayList<>();
        player.orbs = new ArrayList<>();
        player.stance = new NeutralStance();
        player.hand = new CardGroup(CardGroup.CardGroupType.HAND) {
            @Override public void refreshHandLayout() { handRefreshes++; }
        };
        player.drawPile = new CardGroup(CardGroup.CardGroupType.DRAW_PILE);
        player.discardPile = new CardGroup(CardGroup.CardGroupType.DISCARD_PILE);
        screen.selectedCards = new CardGroup(CardGroup.CardGroupType.UNSPECIFIED);
        screen.wereCardsRetrieved = true;
    }

    public static void run() throws Exception {
        inCombat(test -> {
            test.testNativeActions();
            test.testRadixSort();
            test.testInsertionSort();
            test.testChainInjection();
        });
        System.out.println("draw_pile_card_batch_ok");
    }

    static void inCombat(Consumer<DrawPileCardBatchTest> tests) throws InstantiationException {
        AbstractRoom room = AbstractDungeon.getCurrRoom();
        AbstractRoom.RoomPhase oldPhase = room.phase;
        MonsterGroup oldMonsters = room.monsters;
        SoulGroup oldSouls = room.souls;
        AbstractPlayer oldPlayer = AbstractDungeon.player;
        GameActionManager oldManager = AbstractDungeon.actionManager;
        HandCardSelectScreen oldHand = AbstractDungeon.handCardSelectScreen;
        GridCardSelectScreen oldGrid = AbstractDungeon.gridSelectScreen;
        boolean oldScreenUp = AbstractDungeon.isScreenUp;
        int oldNumPlaced = PutOnDeckAction.numPlaced;
        List<AbstractCard> oldDrawHistory = new ArrayList<>(DrawCardAction.drawnCards);
        try {
            AbstractDungeon.actionManager = new GameActionManager();
            DrawPileCardBatchTest test = new DrawPileCardBatchTest();
            AbstractDungeon.player = test.player;
            AbstractDungeon.handCardSelectScreen = test.screen;
            AbstractDungeon.gridSelectScreen = bare(GridCardSelectScreen.class);
            AbstractDungeon.gridSelectScreen.selectedCards = new ArrayList<>();
            AbstractDungeon.isScreenUp = false;
            room.monsters = new MonsterGroup(new AbstractMonster[]{test.target, test.other});
            room.souls = new ImmediateSouls();
            tests.accept(test);
        } finally {
            room.phase = oldPhase;
            room.monsters = oldMonsters;
            room.souls = oldSouls;
            AbstractDungeon.player = oldPlayer;
            AbstractDungeon.actionManager = oldManager;
            AbstractDungeon.handCardSelectScreen = oldHand;
            AbstractDungeon.gridSelectScreen = oldGrid;
            AbstractDungeon.isScreenUp = oldScreenUp;
            PutOnDeckAction.numPlaced = oldNumPlaced;
            DrawCardAction.drawnCards.clear();
            DrawCardAction.drawnCards.addAll(oldDrawHistory);
        }
    }

    private void testNativeActions() {
        StackPush push = new StackPush();
        RegretGreedy regret = new RegretGreedy();
        checkCard(push, AbstractCard.CardRarity.COMMON);
        checkCard(regret, AbstractCard.CardRarity.COMMON);
        queue(push);
        check(actions.size() == 2 && actions.get(0) instanceof DamageAction
                && actions.get(1) instanceof PutOnDeckAction && actions.get(1).amount == 1,
                "Stack Push queues native selection after the hit");
        drain();
        equal(8, target.lastDamageTaken, "Stack Push hits with an empty hand");
        queue(regret);
        check(actions.size() == 3 && actions.get(0) instanceof GainBlockAction
                && actions.get(1) instanceof DrawCardAction && actions.get(1).amount == 1
                && actions.get(2) instanceof DiscardPileToTopOfDeckAction,
                "Regret Greedy queues Block, draw 1, then native retrieval");
        drain();
        equal(6, player.currentBlock, "Regret Greedy blocks with empty piles");
        check(player.drawPile.isEmpty() && screen.opens == 0, "empty sources move nothing");

        push.upgrade();
        AbstractCard keep = pileCard(0);
        AbstractCard chosen = pileCard(2);
        player.hand.group.addAll(Arrays.asList(keep, chosen));
        queue(push);
        openSelection(PutOnDeckAction.class);
        equal(11, target.lastDamageTaken, "upgraded Stack Push damage");
        screen.choose(player, chosen);
        drain();
        check(player.hand.group.equals(Arrays.asList(keep)) && player.drawPile.getTopCard() == chosen,
                "only the chosen card moves to the top");

        regret.upgrade();
        player.currentBlock = 0;
        AbstractCard discarded = pileCard(3);
        player.discardPile.addToTop(discarded);
        queue(regret);
        drain();
        equal(9, player.currentBlock, "upgraded Regret Greedy Block");
        check(player.hand.group.equals(Arrays.asList(keep, chosen)) && player.discardPile.isEmpty()
                && player.drawPile.group.equals(Arrays.asList(discarded)),
                "draw the previous top before returning the discarded card to the draw pile");
        player.hand.clear();
        player.drawPile.clear();
    }

    private void testRadixSort() {
        RadixSort card = new RadixSort();
        checkCard(card, AbstractCard.CardRarity.UNCOMMON);
        card.applyPowers();
        check(card.damage == 6 && !card.isDamageModified, "empty pile has no preview bonus");

        AbstractCard discounted = pileCard(2);
        discounted.costForTurn = 1;
        List<AbstractCard> original = Arrays.asList(pileCard(-1), pileCard(0), pileCard(1), discounted, pileCard(-2));
        player.drawPile.group.addAll(original);
        card.applyPowers();
        card.applyPowers();
        check(card.damage == 15 && card.baseDamage == 6 && card.isDamageModified,
                "only 0, 1 and the shared X/unplayable cost count, even on repeated previews");
        queue(card);
        drain();
        equal(15, target.lastDamageTaken, "base hit matches the preview");

        discounted.costForTurn = 2;
        card.calculateCardDamage(target);
        equal(18, card.damage, "target preview immediately sees a new turn cost");
        player.powers.add(new StrengthPower(player, 2));
        player.powers.add(new WeakPower(player, 1, false));
        target.powers.add(new VulnerablePower(target, 1, false));
        card.applyPowers();
        equal(15, card.damage, "Strength and Weak apply after the cost bonus");
        queue(card);
        check(card.damage == 22 && card.baseDamage == 6 && card.isDamageModified,
                "Vulnerable uses the native damage calculation without changing base damage");
        drain();
        equal(22, target.lastDamageTaken, "targeted hit matches the preview");
        player.powers.clear();
        target.powers.clear();

        card.upgrade();
        queue(card);
        drain();
        equal(24, target.lastDamageTaken, "upgraded hit uses 8 plus 4 per cost");
        check(card.baseDamage == 8 && card.magicNumber == 4 && player.drawPile.group.equals(original),
                "upgraded previews and hits preserve the base and draw order");
        AbstractDungeon.getCurrRoom().phase = AbstractRoom.RoomPhase.COMPLETE;
        card.calculateCardDamage(target);
        check(card.damage == 8 && !card.isDamageModified, "leaving combat clears the bonus");
        AbstractDungeon.getCurrRoom().phase = AbstractRoom.RoomPhase.COMBAT;
        card.applyPowers();
        AbstractDungeon.player = null;
        card.applyPowers();
        check(card.damage == 8 && !card.isDamageModified, "no player means base damage only");
        AbstractDungeon.player = player;
        player.drawPile.clear();
    }

    private void testInsertionSort() {
        InsertionSort card = new InsertionSort();
        checkCard(card, AbstractCard.CardRarity.UNCOMMON);
        int opens = screen.opens;
        player.currentBlock = 0;
        queue(card);
        check(actions.size() == 3 && actions.get(0) instanceof DamageAction
                && actions.get(1) instanceof GainBlockAction && actions.get(2) instanceof SelectHandCardsAction,
                "damage, Block, then shared hand selection");
        drain();
        equal(8, target.lastDamageTaken, "base Insertion Sort damage");
        equal(4, player.currentBlock, "base Insertion Sort Block");
        check(screen.opens == opens && player.drawPile.isEmpty(), "empty hand skips selection");

        card.upgrade();
        player.currentBlock = 0;
        AbstractCard x = pileCard(-1);
        AbstractCard high = pileCard(3);
        RadixSort low = new RadixSort();
        AbstractCard zero = pileCard(0);
        player.drawPile.group.addAll(Arrays.asList(x, high, low, zero));
        AbstractCard chosen = pileCard(5);
        chosen.costForTurn = 2;
        RadixSort keep = new RadixSort();
        player.hand.group.addAll(Arrays.asList(chosen, keep));
        queue(card);
        AbstractGameAction selection = openSelection(SelectHandCardsAction.class);
        equal(11, target.lastDamageTaken, "upgraded Insertion Sort damage");
        equal(6, player.currentBlock, "upgraded Insertion Sort Block");
        selection.update();
        check(AbstractDungeon.isScreenUp && screen.opens == opens + 1
                && !screen.canPickZero && !screen.upTo && !screen.selectionReason.isEmpty(),
                "open only once and require exactly one card");
        int refreshes = handRefreshes;
        chosen.hover();
        float hoveredScale = chosen.targetDrawScale;
        screen.choose(player, chosen);
        drain();
        selection.update();
        check(screen.wereCardsRetrieved && screen.selectedCards.isEmpty()
                && player.hand.group.equals(Arrays.asList(keep)), "collect only the chosen card once");
        check(player.drawPile.group.equals(Arrays.asList(x, high, chosen, low, zero))
                && DrawPileOrder.isSortedAscending(player.drawPile.group, CardCostOrder::effectiveCost),
                "insert by turn cost and preserve ascending draw order");
        equal(refreshes + 1, handRefreshes, "refresh the hand layout once on collection");
        check(chosen.targetDrawScale < hoveredScale, "the inserted card no longer uses its hovered scale");
        equal(21, low.damage, "refresh powers in the draw pile after insertion");
        equal(21, keep.damage, "refresh the remaining hand against the updated pile");

        queue(card);
        openSelection(SelectHandCardsAction.class);
        screen.choose(player, keep);
        drain();
        check(player.hand.isEmpty() && player.drawPile.group.equals(Arrays.asList(x, high, chosen, keep, low, zero)),
                "the only hand card draws after an existing tie");
        player.drawPile.clear();
    }

    private void testChainInjection() {
        ChainInjection card = new ChainInjection();
        checkCard(card, AbstractCard.CardRarity.UNCOMMON);
        queue(card);
        check(actions.get(0) instanceof DamageAction, "Chain Injection hits before applying stacks");
        drain();
        equal(8, target.lastDamageTaken, "base Chain Injection damage");
        equal(4, stacks(target), "unmarked target receives the base stacks");
        equal(0, stacks(other), "no spread on the first application");
        target.getPower(MasterTheoremPower.POWER_ID).amount = 0;
        queue(card);
        drain();
        equal(4, stacks(target), "zero stacks count as unmarked");
        equal(0, stacks(other), "zero stacks do not spread");

        card.upgrade();
        FocusPower focus = new FocusPower(player, 2);
        player.powers.add(focus);
        player.powers.add(new BigConstantPower(player));
        equal(16, GoldCardVariable.theoremAmount(card), "preview includes Focus before Big Constant");
        queue(card);
        drain();
        equal(11, target.lastDamageTaken, "upgraded Chain Injection damage");
        equal(20, stacks(target), "only newly applied stacks are amplified");
        equal(16, stacks(other), "spread applies the same amplified amount");

        target.currentHealth = 1;
        queue(card);
        focus.amount = 3;
        drain();
        check(target.isDying && stacks(target) == 0, "a lethal hit clears the original mark");
        equal(34, stacks(other), "spread survives a lethal hit and uses Focus at resolution");
    }

    private static int stacks(AbstractMonster monster) {
        AbstractPower power = monster.getPower(MasterTheoremPower.POWER_ID);
        return power == null ? 0 : power.amount;
    }

    void queue(AbstractCard card) {
        AbstractMonster enemy = card.target == AbstractCard.CardTarget.ENEMY ? target : null;
        card.calculateCardDamage(enemy);
        card.use(player, enemy);
    }

    private AbstractGameAction openSelection(Class<? extends AbstractGameAction> type) {
        // Native hits can insert a WaitAction ahead of the selection.
        while (!actions.isEmpty() && !type.isInstance(actions.get(0))) { resolveNext(); }
        check(!actions.isEmpty(), "missing " + type.getSimpleName());
        AbstractGameAction selection = actions.get(0);
        selection.update();
        check(AbstractDungeon.isScreenUp && screen.numCardsToSelect == 1, "wait for a single choice");
        return selection;
    }

    void resolveNext() {
        AbstractGameAction action = actions.remove(0);
        for (int i = 0; i < 100 && !action.isDone; i++) { action.update(); }
        check(action.isDone, "action failed to finish: " + action.getClass().getSimpleName());
    }

    void drain() {
        while (!actions.isEmpty()) { resolveNext(); }
    }

    private void checkCard(AbstractCard card, AbstractCard.CardRarity rarity) {
        boolean skill = card instanceof RegretGreedy;
        check(card.cost == 1 && card.rarity == rarity
                && card.type == (skill ? AbstractCard.CardType.SKILL : AbstractCard.CardType.ATTACK)
                && card.target == (skill ? AbstractCard.CardTarget.SELF : AbstractCard.CardTarget.ENEMY)
                && !player.getStartingDeck().contains(card.cardID), card.name + " properties and starting deck");
    }

    static AbstractCard pileCard(int cost) {
        AbstractCard card = new MemoryGuard();
        card.cost = card.costForTurn = cost;
        return card;
    }

    private static ProbeEnemy enemy() throws InstantiationException {
        ProbeEnemy enemy = bare(ProbeEnemy.class);
        enemy.currentHealth = enemy.maxHealth = 500;
        enemy.hb = new Hitbox(10, 10);
        enemy.tint = new TintEffect();
        enemy.powers = new ArrayList<>();
        return enemy;
    }

    private static final class ProbeEnemy extends JawWorm {
        private ProbeEnemy() { super(0, 0); }
        @Override public void applyPowers() { }
        @Override public void damage(DamageInfo info) {
            this.lastDamageTaken = Math.min(info.output, this.currentHealth);
            this.currentHealth -= this.lastDamageTaken;
            if (this.currentHealth == 0) {
                this.isDying = true;
                this.powers.clear();
            }
        }
    }

    private static final class ImmediateSouls extends SoulGroup {
        @Override public void onToDeck(AbstractCard card, boolean random) {
            check(!random, "top-deck actions must not shuffle");
            AbstractDungeon.player.drawPile.addToTop(card);
        }
    }

    static void equal(int expected, int actual, String label) {
        check(expected == actual, label + ": expected " + expected + ", got " + actual);
    }

    static void check(boolean condition, String message) {
        if (!condition) { throw new AssertionError(message); }
    }
}
