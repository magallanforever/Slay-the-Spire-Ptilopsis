package Ptilopsis.threads;

import Ptilopsis.actions.GenerateDiscountedPowersAction;
import Ptilopsis.cards.BootThread;
import Ptilopsis.cards.DelayCompensation;
import Ptilopsis.cards.Enkephalin;
import Ptilopsis.character.PtilopsisCharacter;
import Ptilopsis.powers.DelayCompensationPower;
import Ptilopsis.powers.RandomFormPower;
import basemod.ReflectionHacks;
import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.actions.GameActionManager;
import com.megacrit.cardcrawl.actions.common.ApplyPowerAction;
import com.megacrit.cardcrawl.actions.common.DrawCardAction;
import com.megacrit.cardcrawl.actions.common.MakeTempCardInDrawPileAction;
import com.megacrit.cardcrawl.actions.common.RemoveSpecificPowerAction;
import com.megacrit.cardcrawl.actions.utility.DrawPileToHandAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.cards.CardGroup;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.random.Random;
import java.util.List;

final class DelayCompensationTest {
    static void run(AbstractPlayer player) {
        CardGroup common = AbstractDungeon.srcCommonCardPool;
        CardGroup uncommon = AbstractDungeon.srcUncommonCardPool;
        CardGroup rare = AbstractDungeon.srcRareCardPool;
        CardGroup hand = player.hand;
        CardGroup drawPile = player.drawPile;
        CardGroup discardPile = player.discardPile;
        CardGroup exhaustPile = player.exhaustPile;
        Random rng = AbstractDungeon.cardRandomRng;
        Random shuffleRng = AbstractDungeon.shuffleRng;
        try {
            AbstractDungeon.actionManager = new GameActionManager();
            AbstractDungeon.cardRandomRng = new Random(21L);
            AbstractDungeon.shuffleRng = new Random(22L);
            AbstractDungeon.srcCommonCardPool = new CardGroup(CardGroup.CardGroupType.CARD_POOL);
            AbstractDungeon.srcUncommonCardPool = new CardGroup(CardGroup.CardGroupType.CARD_POOL);
            AbstractDungeon.srcRareCardPool = new CardGroup(CardGroup.CardGroupType.CARD_POOL);
            player.hand = new CardGroup(CardGroup.CardGroupType.HAND) {
                @Override public void refreshHandLayout() { }
            };
            player.drawPile = new CardGroup(CardGroup.CardGroupType.DRAW_PILE);
            player.discardPile = new CardGroup(CardGroup.CardGroupType.DISCARD_PILE);
            player.exhaustPile = new CardGroup(CardGroup.CardGroupType.EXHAUST_PILE);
            DelayCompensation card = new DelayCompensation();
            check(card.cost == 1 && card.exhaust && card.rarity == AbstractCard.CardRarity.COMMON
                    && card.type == AbstractCard.CardType.SKILL, "base card settings");
            card.use(player, null);
            List<AbstractGameAction> actions = AbstractDungeon.actionManager.actions;
            check(actions.size() == 2 && actions.get(0) instanceof GenerateDiscountedPowersAction
                    && actions.get(0).amount == 3 && actions.get(1) instanceof ApplyPowerAction
                    && actions.get(1).amount == 3, "generate 3 cards and grant 3 upcoming turns");
            card.upgrade();
            card.upgrade();
            check(card.cost == 0 && card.exhaust && card.timesUpgraded == 1, "upgrade changes only cost");
            actions.clear();

            for (int cost : new int[] {0, 1, 3}) {
                AbstractDungeon.srcCommonCardPool.clear();
                CostPower template = new CostPower(cost);
                AbstractDungeon.srcCommonCardPool.addToTop(template);
                AbstractDungeon.srcCommonCardPool.addToTop(new BootThread());
                AbstractCard foreign = new CostPower(7);
                foreign.color = PtilopsisCharacter.Enums.PTILOPSIS_COLOR == AbstractCard.CardColor.GREEN
                        ? AbstractCard.CardColor.RED : AbstractCard.CardColor.GREEN;
                AbstractDungeon.srcCommonCardPool.addToTop(foreign);
                GenerateDiscountedPowersAction generate = new GenerateDiscountedPowersAction(player, 3);
                generate.update();
                generate.update();
                check(actions.size() == 3, "create exactly 3, allowing repeated choices from a small pool");
                AbstractCard previous = null;
                for (AbstractGameAction action : actions) {
                    check(action instanceof MakeTempCardInDrawPileAction && action.amount == 1,
                            "generated cards go into the draw pile");
                    AbstractCard generated = ReflectionHacks.getPrivate(action,
                            MakeTempCardInDrawPileAction.class, "cardToMake");
                    check(generated != template && generated != previous
                            && generated.type == AbstractCard.CardType.POWER
                            && generated.color == PtilopsisCharacter.Enums.PTILOPSIS_COLOR,
                            "only independent copies of own-class Powers are generated");
                    check(generated.cost == Math.max(0, cost - 1), "discount never becomes X-cost");
                    generated.resetAttributes();
                    check(generated.costForTurn == Math.max(0, cost - 1)
                            && generated.makeStatEquivalentCopy().cost == Math.max(0, cost - 1),
                            "discount survives turn reset and draw-pile action's copy");
                    check((Boolean) ReflectionHacks.getPrivate(action, MakeTempCardInDrawPileAction.class, "randomSpot"),
                            "insert cards at random positions");
                    previous = generated;
                }
                check(template.cost == cost && foreign.cost == 7, "generation does not mutate pool templates");
                actions.clear();
            }
            AbstractDungeon.srcCommonCardPool.clear();
            new GenerateDiscountedPowersAction(player, 3).update();
            check(actions.isEmpty(), "empty Power pool terminates safely");

            QuietPower power = new QuietPower(player, 3);
            power.atEndOfTurn(true);
            power.atEndOfRound();
            check(power.amount == 3 && actions.isEmpty(), "application turn does not consume a future turn");
            AbstractCard ability = new CostPower(2);
            AbstractCard skill = new BootThread();
            player.drawPile.addToTop(ability);
            player.drawPile.addToTop(skill);
            power.atStartOfTurnPostDraw();
            check(power.amount == 2 && actions.size() == 1, "first future turn consumes one duration");
            AbstractGameAction draw = actions.remove(0);
            check(draw instanceof DrawPileToHandAction && draw.amount == 1, "additional draw is Power-filtered");
            draw.update();
            check(player.hand.contains(ability) && !player.hand.contains(skill), "draws a Power past a Skill");
            power.atStartOfTurnPostDraw();
            draw = actions.remove(0);
            draw.update();
            check(power.amount == 1 && player.hand.size() == 1 && player.drawPile.contains(skill),
                    "no Power means no substitute draw, but still consumes a turn");
            power.atStartOfTurnPostDraw();
            check(power.amount == 0 && actions.size() == 2
                    && actions.get(0) instanceof DrawPileToHandAction
                    && actions.get(1) instanceof RemoveSpecificPowerAction, "third turn draws before expiration");
            actions.clear();
            power.atStartOfTurnPostDraw();
            check(actions.isEmpty(), "no fourth-turn draw");
            power = new QuietPower(player, 2);
            power.stackPower(3);
            check(power.amount == 5 && power.description.contains("5"), "reapplications extend duration");
            power.atStartOfTurn();
            check(actions.isEmpty(), "without Random Form, the Power draw stays in its post-draw phase");
            testRandomFormPriority(player);
        } finally {
            AbstractDungeon.srcCommonCardPool = common;
            AbstractDungeon.srcUncommonCardPool = uncommon;
            AbstractDungeon.srcRareCardPool = rare;
            AbstractDungeon.cardRandomRng = rng;
            AbstractDungeon.shuffleRng = shuffleRng;
            player.hand = hand;
            player.drawPile = drawPile;
            player.discardPile = discardPile;
            player.exhaustPile = exhaustPile;
            AbstractDungeon.actionManager = new GameActionManager();
        }
        System.out.println("delay_compensation_ok");
    }

    private static void testRandomFormPriority(AbstractPlayer player) {
        RandomFormPower form = new RandomFormPower(player, 2);
        DelayCompensationPower compensation = new QuietPower(player, 1);
        player.powers.add(form);
        player.powers.add(compensation);
        try {
            player.hand.clear();
            for (int i = 0; i < 9; i++) { player.hand.addToTop(new BootThread()); }
            AbstractCard ability = new CostPower(2);
            AbstractCard skill = new BootThread();
            player.drawPile.clear();
            player.drawPile.addToTop(ability);
            player.drawPile.addToTop(skill);

            // Use the engine's turn-start order around the draw that Random Form modifies.
            player.applyStartOfTurnPowers();
            DrawCardAction normalDraw = new DrawCardAction(player, RandomFormPower.turnDraw(player, 5));
            AbstractDungeon.actionManager.addToBottom(normalDraw);
            player.applyStartOfTurnPostDrawPowers();
            List<AbstractGameAction> actions = AbstractDungeon.actionManager.actions;
            check(actions.size() == 3 && actions.get(0) instanceof DrawPileToHandAction
                    && actions.get(1) instanceof RemoveSpecificPowerAction && actions.get(2) == normalDraw,
                    "targeted draw and expiration precede the hand refill exactly once");
            actions.remove(0).update();
            check(player.hand.size() == 10 && player.hand.contains(ability) && player.drawPile.contains(skill),
                    "the targeted Power takes the last hand slot ahead of the top Skill");
        } finally {
            player.powers.remove(compensation);
            player.powers.remove(form);
        }
    }

    private static class CostPower extends Enkephalin {
        private final int originalCost;
        CostPower(int cost) { this.originalCost = cost; this.cost = this.costForTurn = cost; }
        @Override public AbstractCard makeCopy() { return new CostPower(this.originalCost); }
    }

    private static class QuietPower extends DelayCompensationPower {
        QuietPower(AbstractPlayer player, int turns) { super(player, turns); }
        @Override public void flash() { }
    }

    private static void check(boolean condition, String message) {
        if (!condition) { throw new AssertionError(message); }
    }
}
