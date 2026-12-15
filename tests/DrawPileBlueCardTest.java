package Ptilopsis.cards;

import Ptilopsis.powers.SortedCachePower;
import Ptilopsis.threads.ThreadCombatTest.ProbeBlockPlayer;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.actions.common.ApplyPowerAction;
import com.megacrit.cardcrawl.actions.common.DamageAllEnemiesAction;
import com.megacrit.cardcrawl.actions.common.GainBlockAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.cards.CardGroup;
import com.megacrit.cardcrawl.cards.DamageInfo;
import com.megacrit.cardcrawl.core.OverlayMenu;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon.CurrentScreen;
import com.megacrit.cardcrawl.helpers.ImageMaster;
import com.megacrit.cardcrawl.monsters.AbstractMonster;
import com.megacrit.cardcrawl.powers.AbstractPower;
import com.megacrit.cardcrawl.powers.DexterityPower;
import com.megacrit.cardcrawl.powers.EnergizedBluePower;
import com.megacrit.cardcrawl.powers.FrailPower;
import com.megacrit.cardcrawl.powers.StrengthPower;
import com.megacrit.cardcrawl.random.Random;
import com.megacrit.cardcrawl.rooms.AbstractRoom;
import com.megacrit.cardcrawl.rooms.MonsterRoom;
import com.megacrit.cardcrawl.screens.CombatRewardScreen;
import com.megacrit.cardcrawl.screens.select.GridCardSelectScreen;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static Ptilopsis.cards.DrawPileCardBatchTest.check;
import static Ptilopsis.cards.DrawPileCardBatchTest.equal;
import static Ptilopsis.cards.DrawPileCardBatchTest.pileCard;
import static Ptilopsis.threads.ThreadCombatTest.bare;

public final class DrawPileBlueCardTest {
    private final DrawPileCardBatchTest combat;
    private final ProbeBlockPlayer player;
    private final List<AbstractGameAction> actions;
    private final ProbePile pile = new ProbePile();
    private final MockGrid grid;

    private DrawPileBlueCardTest(DrawPileCardBatchTest combat, MockGrid grid) {
        this.combat = combat;
        this.player = combat.player;
        this.actions = combat.actions;
        this.player.drawPile = pile;
        this.grid = grid;
        grid.selectedCards = new ArrayList<>();
        AbstractDungeon.gridSelectScreen = grid;
    }

    public static void run() throws Exception {
        TextureRegion region = new TextureRegion(ImageMaster.WHITE_SQUARE_IMG);
        for (String icon : new String[]{"armor", "energized_blue"}) {
            AbstractPower.atlas.addRegion("48/" + icon, region);
            AbstractPower.atlas.addRegion("128/" + icon, region);
        }
        AbstractRoom room = AbstractDungeon.getCurrRoom();
        AbstractRoom nextRoom = bare(MonsterRoom.class);
        MockGrid grid = bare(MockGrid.class);
        Random oldRng = AbstractDungeon.shuffleRng;
        CurrentScreen oldScreen = AbstractDungeon.screen;
        CurrentScreen oldPrevious = AbstractDungeon.previousScreen;
        OverlayMenu oldOverlay = AbstractDungeon.overlayMenu;
        CombatRewardScreen oldRewards = AbstractDungeon.combatRewardScreen;
        try {
            AbstractDungeon.previousScreen = null;
            AbstractDungeon.overlayMenu = bare(OverlayMenu.class);
            AbstractDungeon.combatRewardScreen = bare(CombatRewardScreen.class);
            AbstractDungeon.combatRewardScreen.rewards = new ArrayList<>();
            DrawPileCardBatchTest.inCombat(combat -> {
                DrawPileBlueCardTest test = new DrawPileBlueCardTest(combat, grid);
                test.testQuickSelect(nextRoom);
                test.testBogoSort();
                test.testSortedCache();
            });
        } finally {
            AbstractDungeon.currMapNode.room = room;
            AbstractDungeon.shuffleRng = oldRng;
            AbstractDungeon.screen = oldScreen;
            AbstractDungeon.previousScreen = oldPrevious;
            AbstractDungeon.overlayMenu = oldOverlay;
            AbstractDungeon.combatRewardScreen = oldRewards;
        }
        System.out.println("draw_pile_blue_cards_ok");
    }

    private void testQuickSelect(AbstractRoom nextRoom) {
        QuickSelect card = new QuickSelect();
        checkCard(card, 1, AbstractCard.CardType.SKILL, AbstractCard.CardTarget.SELF);
        check(card.exhaust && card.baseBlock == 6, "Quick Select exhausts and has 6 base Block");
        combat.queue(card);
        combat.drain();
        check(player.currentBlock == 6 && grid.opens == 0 && pile.isEmpty(), "empty pile skips selection");

        card.upgrade();
        check(card.exhaust && card.cost == 0 && card.baseBlock == 9, "upgraded Quick Select costs 0 and exhausts");
        player.currentBlock = 0;
        AbstractCard top = pileCard(0);
        pile.addToTop(top);
        combat.queue(card);
        combat.drain();
        check(player.currentBlock == 9 && grid.opens == 0 && pile.size() == 1 && pile.getTopCard() == top,
                "one card stays on top without a grid");

        AbstractCard selected = new Magallan();
        selected.costForTurn = 11;
        selected.isCostModifiedForTurn = true;
        int baseCost = selected.cost;
        AbstractCard bottom = pileCard(2);
        pile.addToBottom(selected);
        pile.addToBottom(bottom);
        AbstractGameAction choice = openGrid(card);
        choice.update();
        check(grid.opens == 1 && grid.targetGroup == pile && AbstractDungeon.isScreenUp && !choice.isDone,
                "open the actual draw pile once and wait for the player");
        int refreshes = pile.refreshes;
        grid.choose(selected);
        combat.drain();
        choice.update();
        check(pile.group.equals(Arrays.asList(bottom, top, selected)) && grid.selectedCards.isEmpty(),
                "move only the chosen card and clear the result");
        check(selected.cost == baseCost && selected.costForTurn == 11 && selected.isCostModifiedForTurn,
                "Quick Select preserves both the high base cost and the current discount");
        equal(refreshes + 1, pile.refreshes, "refresh the pile once after the move");

        AbstractRoom room = AbstractDungeon.getCurrRoom();
        openGrid(card);
        grid.selectedCards.add(bottom);
        room.phase = AbstractRoom.RoomPhase.COMPLETE;
        combat.drain();
        check(!AbstractDungeon.isScreenUp && grid.selectedCards.isEmpty() && pile.getTopCard() == selected,
                "combat end closes the active grid and cancels the choice");
        room.phase = AbstractRoom.RoomPhase.COMBAT;
        openGrid(card);
        grid.choose(bottom);
        nextRoom.phase = AbstractRoom.RoomPhase.COMBAT;
        nextRoom.monsters = room.monsters;
        AbstractDungeon.currMapNode.room = nextRoom;
        combat.drain();
        check(grid.selectedCards.isEmpty() && pile.getTopCard() == selected, "another combat cannot resolve this grid");
        AbstractDungeon.currMapNode.room = room;
        openGrid(card);
        AbstractDungeon.currMapNode.room = nextRoom;
        grid.targetGroup = player.discardPile;
        AbstractCard unrelated = pileCard(1);
        grid.selectedCards.add(unrelated);
        combat.drain();
        check(AbstractDungeon.isScreenUp && grid.selectedCards.contains(unrelated),
                "a grid reused by the new room keeps its own selection");
        grid.selectedCards.clear();
        AbstractDungeon.isScreenUp = false;
        AbstractDungeon.screen = CurrentScreen.NONE;
        AbstractDungeon.currMapNode.room = room;
        pile.clear();
    }

    private AbstractGameAction openGrid(QuickSelect card) {
        player.currentBlock = 0;
        combat.queue(card);
        check(actions.size() == 2 && actions.get(0) instanceof GainBlockAction, "Block precedes the grid");
        combat.resolveNext();
        AbstractGameAction choice = actions.get(0);
        choice.update();
        check(player.currentBlock == 9 && AbstractDungeon.isScreenUp, "Block resolves before the choice");
        return choice;
    }

    private void testBogoSort() {
        BogoSort card = new BogoSort();
        checkCard(card, 2, AbstractCard.CardType.SKILL, AbstractCard.CardTarget.ALL_ENEMY);
        check(card.exhaust, "Bogo Sort exhausts");
        player.currentBlock = 0;
        player.powers.add(new DexterityPower(player, 9));
        player.powers.add(new FrailPower(player, 1, false));
        player.powers.add(new StrengthPower(player, 5));
        AbstractCard discounted = pileCard(12);
        discounted.costForTurn = 0;
        List<AbstractCard> original = Arrays.asList(pileCard(-1), pileCard(4), pileCard(3), pileCard(2),
                pileCard(1), discounted);
        pile.group.addAll(original);
        AbstractDungeon.shuffleRng = new Random(25L);
        CardGroup expected = new CardGroup(CardGroup.CardGroupType.DRAW_PILE);
        expected.group.addAll(original);
        expected.shuffle(new Random(25L));
        int inversions = DrawPileOrder.countInversions(expected.group, CardCostOrder::effectiveCost);
        check(inversions > 0 && DrawPileOrder.isSortedAscending(original, CardCostOrder::effectiveCost),
                "the fixture starts sorted and its seeded shuffle has inversions");
        int refreshes = pile.refreshes;
        combat.queue(card);
        check(actions.size() == 1 && pile.group.equals(original), "shuffle only at action resolution");
        combat.resolveNext();
        check(pile.group.equals(expected.group) && pile.refreshes == refreshes + 1
                && AbstractDungeon.shuffleRng.counter == 1, "shuffle once with the dungeon RNG and refresh the pile");
        check(actions.size() == 2 && actions.get(0) instanceof GainBlockAction
                && actions.get(0).amount == inversions && actions.get(1) instanceof DamageAllEnemiesAction,
                "raw post-shuffle Block ignores Dexterity and Frail, then hit all enemies");
        DamageAllEnemiesAction hit = (DamageAllEnemiesAction) actions.get(1);
        check(hit.damageType == DamageInfo.DamageType.THORNS && hit.attackEffect == AbstractGameAction.AttackEffect.BLUNT_LIGHT
                && Arrays.equals(hit.damage, new int[]{inversions, inversions}), "THORNS damage ignores Strength");
        combat.drain();
        equal(inversions, player.currentBlock, "gain exactly the post-shuffle inversion count");
        for (AbstractMonster enemy : AbstractDungeon.getMonsters().monsters) {
            equal(inversions, enemy.lastDamageTaken, "each enemy takes the post-shuffle amount");
        }
        player.powers.clear();

        card.upgrade();
        check(card.cost == 1 && card.exhaust, "upgraded Bogo Sort costs 1 and exhausts");
        pile.clear();
        combat.queue(card);
        combat.resolveNext();
        check(actions.isEmpty() && AbstractDungeon.shuffleRng.counter == 1, "empty pile grants nothing and consumes no RNG");
        pile.group.addAll(Arrays.asList(pileCard(2), pileCard(2), pileCard(2)));
        AbstractDungeon.shuffleRng = null;
        combat.queue(card);
        combat.resolveNext();
        check(actions.isEmpty() && pile.fallbackShuffles == 1 && AbstractDungeon.shuffleRng == null,
                "native fallback shuffles tied costs without rewards or a leaked RNG");
        AbstractDungeon.shuffleRng = new Random(17L);
        combat.queue(card);
        player.isDead = true;
        combat.resolveNext();
        player.isDead = false;
        combat.queue(card);
        AbstractDungeon.getCurrRoom().phase = AbstractRoom.RoomPhase.COMPLETE;
        combat.resolveNext();
        AbstractDungeon.getCurrRoom().phase = AbstractRoom.RoomPhase.COMBAT;
        check(actions.isEmpty() && AbstractDungeon.shuffleRng.counter == 0, "death and combat end cancel the shuffle");
        pile.clear();
    }

    private void testSortedCache() {
        SortedCache card = new SortedCache();
        checkCard(card, 1, AbstractCard.CardType.POWER, AbstractCard.CardTarget.SELF);
        combat.queue(card);
        combat.drain();
        AbstractPower cache = player.getPower(SortedCachePower.POWER_ID);
        check(cache instanceof SortedCachePower && cache.amount == 8, "apply 8 Block per turn");
        cache.atEndOfTurnPreEndTurnCards(true);
        check(actions.isEmpty(), "empty pile gives no rewards");
        AbstractCard expensive = pileCard(12);
        pile.group.addAll(Arrays.asList(pileCard(-1), pileCard(2), pileCard(2), expensive));
        cache.atEndOfTurnPreEndTurnCards(true);
        check(actions.isEmpty(), "out-of-order draw pile gives no rewards");
        expensive.costForTurn = 0;
        cache.atEndOfTurnPreEndTurnCards(false);
        check(actions.isEmpty(), "enemy turns never trigger Sorted Cache");
        player.powers.add(new DexterityPower(player, 9));
        player.powers.add(new FrailPower(player, 1, false));
        checkRewards(cache, 8, 1);

        card.upgrade();
        check(card.cost == 1 && card.magicNumber == 12, "Sorted Cache upgrades to 12 without changing cost");
        combat.queue(card);
        combat.drain();
        check(player.getPower(SortedCachePower.POWER_ID) == cache && cache.amount == 20
                && cache.description.contains("#y20 ") && cache.description.contains("#y2 "),
                "base and upgraded applications share one power with both totals");
        checkRewards(cache, 20, 2);

        player.powers.remove(cache);
        pile.clear();
        pile.addToTop(expensive);
        combat.queue(card);
        combat.drain();
        checkRewards(player.getPower(SortedCachePower.POWER_ID), 12, 1);
    }

    private void checkRewards(AbstractPower cache, int block, int energy) {
        player.currentBlock = 0;
        int priorEnergy = player.energyGained;
        cache.atEndOfTurnPreEndTurnCards(true);
        check(actions.size() == 2 && actions.get(0) instanceof GainBlockAction
                && actions.get(1) instanceof ApplyPowerAction, "queue Block and next-turn energy together");
        combat.drain();
        equal(block, player.currentBlock, "end-of-turn Block ignores Dexterity and Frail");
        equal(priorEnergy, player.energyGained, "no immediate energy");
        AbstractPower nextTurn = player.getPower(EnergizedBluePower.POWER_ID);
        check(nextTurn instanceof EnergizedBluePower && nextTurn.amount == energy, "apply native next-turn energy");
        nextTurn.onEnergyRecharge();
        combat.drain();
        equal(priorEnergy + energy, player.energyGained, "energy arrives on recharge");
        check(!player.hasPower(EnergizedBluePower.POWER_ID), "the native energy bonus expires after use");
    }

    private void checkCard(AbstractCard card, int cost, AbstractCard.CardType type, AbstractCard.CardTarget target) {
        check(card.cost == cost && card.rarity == AbstractCard.CardRarity.UNCOMMON && card.type == type
                && card.target == target && !player.getStartingDeck().contains(card.cardID),
                card.name + " properties and starting deck");
    }

    private static final class MockGrid extends GridCardSelectScreen {
        int opens;
        @Override public void open(CardGroup group, int count, String prompt, boolean upgrade, boolean transform,
                                   boolean cancel, boolean purge) {
            check(count == 1 && !upgrade && !transform && !cancel && !purge && !prompt.isEmpty(),
                    "require exactly one selection with a localized prompt");
            opens++;
            targetGroup = group;
            AbstractDungeon.screen = CurrentScreen.GRID;
            AbstractDungeon.isScreenUp = true;
        }
        void choose(AbstractCard card) {
            selectedCards.add(card);
            AbstractDungeon.screen = CurrentScreen.NONE;
            AbstractDungeon.isScreenUp = false;
        }
    }

    private static final class ProbePile extends CardGroup {
        int refreshes;
        int fallbackShuffles;
        ProbePile() { super(CardGroupType.DRAW_PILE); }
        @Override public void applyPowers() { refreshes++; super.applyPowers(); }
        @Override public void shuffle() { fallbackShuffles++; super.shuffle(); }
    }
}
