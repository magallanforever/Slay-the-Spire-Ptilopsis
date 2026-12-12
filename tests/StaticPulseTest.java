package Ptilopsis.threads;

import Ptilopsis.actions.DrawNonSkillAction;
import Ptilopsis.actions.StaticPulseAction;
import Ptilopsis.cards.BootThread;
import Ptilopsis.cards.Malloc;
import Ptilopsis.cards.MemoryLeak;
import Ptilopsis.cards.StaticPulse;
import Ptilopsis.character.PtilopsisCharacter;
import Ptilopsis.powers.StaticPulsePower;
import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.actions.GameActionManager;
import com.megacrit.cardcrawl.actions.common.ApplyPowerAction;
import com.megacrit.cardcrawl.actions.common.MakeTempCardInHandAction;
import com.megacrit.cardcrawl.actions.common.RemoveSpecificPowerAction;
import com.megacrit.cardcrawl.actions.utility.UseCardAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.cards.CardGroup;
import com.megacrit.cardcrawl.cards.SoulGroup;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.random.Random;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

final class StaticPulseTest {
    static void run(AbstractPlayer original) throws Exception {
        SoulGroup souls = AbstractDungeon.getCurrRoom().souls;
        Random rng = AbstractDungeon.shuffleRng;
        try {
            TestPlayer player = ThreadCombatTest.bare(TestPlayer.class);
            player.isPlayer = true;
            player.relics = new ArrayList<>();
            player.blights = new ArrayList<>();
            player.powers = new ArrayList<>();
            player.stance = original.stance;
            player.hand = new CardGroup(CardGroup.CardGroupType.HAND) {
                @Override public void refreshHandLayout() { }
            };
            player.drawPile = new CardGroup(CardGroup.CardGroupType.DRAW_PILE);
            player.discardPile = new CardGroup(CardGroup.CardGroupType.DISCARD_PILE);
            player.exhaustPile = new CardGroup(CardGroup.CardGroupType.EXHAUST_PILE);
            AbstractDungeon.player = player;
            AbstractDungeon.actionManager = new GameActionManager();
            AbstractDungeon.shuffleRng = new Random(2026L);
            AbstractDungeon.getCurrRoom().souls = new SoulGroup();
            List<AbstractGameAction> actions = AbstractDungeon.actionManager.actions;

            StaticPulse card = new StaticPulse();
            check(card.cost == 1 && card.exhaust && card.type == AbstractCard.CardType.SKILL
                    && card.rarity == AbstractCard.CardRarity.UNCOMMON, "base card");
            card.use(player, null);
            new UseCardAction(card);
            check(actions.size() == 2 && actions.get(0) instanceof ApplyPowerAction
                    && actions.get(1) instanceof StaticPulseAction,
                    "power is applied after the granting card's use hooks, before pile action");
            actions.clear();
            card.upgrade();
            card.upgrade();
            check(!card.exhaust && card.cost == 1 && card.timesUpgraded == 1
                    && !card.rawDescription.contains("Exhaust"), "upgrade removes only Exhaust");

            QuietPower power = new QuietPower(player);
            player.powers.add(power);
            AbstractCard skill = probe(AbstractCard.CardType.SKILL);
            AbstractCard retained = probe(AbstractCard.CardType.SKILL);
            retained.retain = true;
            AbstractCard discardSkill = probe(AbstractCard.CardType.SKILL);
            AbstractCard xCost = new Malloc();
            player.hand.addToTop(skill);
            player.hand.addToTop(retained);
            player.hand.addToTop(xCost);
            player.discardPile.addToTop(discardSkill);
            AbstractCard existing = probe(AbstractCard.CardType.SKILL);
            player.drawPile.addToTop(existing);
            List<AbstractCard> nonSkills = new ArrayList<>();
            for (AbstractCard.CardType type : new AbstractCard.CardType[] {
                    AbstractCard.CardType.ATTACK, AbstractCard.CardType.POWER,
                    AbstractCard.CardType.STATUS, AbstractCard.CardType.CURSE}) {
                AbstractCard handCard = probe(type);
                AbstractCard discardCard = probe(type);
                player.hand.addToTop(handCard);
                player.discardPile.addToTop(discardCard);
                nonSkills.add(handCard);
                nonSkills.add(discardCard);
            }
            StaticPulseAction setup = new StaticPulseAction(player);
            setup.update();
            setup.update();
            check(player.hand.size() == 3 && player.discardPile.size() == 1
                    && player.discardPile.contains(discardSkill) && player.drawPile.size() == 9,
                    "all and only non-Skills move, original cards are not duplicated");
            for (AbstractCard moved : nonSkills) {
                check(player.drawPile.contains(moved), "preserve each moved card's identity");
            }
            check(GameActionManager.totalDiscardedThisTurn == 0, "shuffle is not a discard");
            check(skill.costForTurn == 0 && skill.cost == 2 && retained.costForTurn == 0
                    && discardSkill.costForTurn == 2 && xCost.cost == -1 && xCost.costForTurn == -1,
                    "discount only current hand Skills, preserving native X-cost semantics");
            MemoryLeak leaking = new MemoryLeak();
            power.discountSkill(leaking);
            leaking.use(player, null);
            Method makeNewCard = MakeTempCardInHandAction.class.getDeclaredMethod("makeNewCard");
            makeNewCard.setAccessible(true);
            AbstractCard copy = (AbstractCard) makeNewCard.invoke(actions.get(1));
            power.onAfterUseCard(leaking, null);
            check(leaking.selfRetain && copy.selfRetain && leaking.costForTurn == 1 && copy.costForTurn == 0,
                    "Memory Leak copies retain the inherited discount after the played original resets");
            leaking.upgrade();
            check(leaking.selfRetain && leaking.cost == 0, "upgraded Memory Leak retains and costs zero");
            actions.clear();
            power.discountSkill(skill);
            // Run native use hooks and native return-to-hand resolution, not just the callback.
            player.hand.removeCard(skill);
            skill.returnToHand = true;
            UseCardAction first = new UseCardAction(skill);
            check(actions.isEmpty() && skill.costForTurn == 0, "first play pays zero, does not draw yet");
            first.update();
            check(player.hand.contains(skill) && skill.costForTurn == 2 && !skill.isCostModifiedForTurn,
                    "returned card immediately regains cost after its first play");
            actions.clear();

            AbstractCard replay = probe(AbstractCard.CardType.SKILL);
            replay.purgeOnUse = replay.isInAutoplay = true;
            new UseCardAction(replay);
            check(actions.size() == 1 && actions.get(0) instanceof DrawNonSkillAction
                    && actions.get(0).amount == 1, "thread replay is the second play and draws once");
            actions.remove(0).update();
            check(player.hand.size() == 4 && player.drawPile.size() == 8
                    && player.drawPile.contains(existing), "targeted draw skips Skills");
            AbstractCard ignored = probe(AbstractCard.CardType.SKILL);
            ignored.dontTriggerOnUseCard = true;
            new UseCardAction(ignored);
            check(actions.isEmpty(), "suppressed use hooks do not advance count");
            power.onUseCard(skill, null);
            check(actions.isEmpty(), "third play does not draw");
            power.stackPower(1);
            power.onUseCard(skill, null);
            check(actions.size() == 1 && actions.remove(0).amount == 1,
                    "old application reaches its pair, new one has only one play");
            power.onUseCard(skill, null);
            check(actions.size() == 1 && actions.remove(0).amount == 1,
                    "second application starts from its own activation");
            power.atEndOfTurn(false);
            check(retained.costForTurn == 0, "enemy-end callback does not expire player buff");
            power.atEndOfTurn(true);
            check(retained.costForTurn == 2 && power.amount == 0 && actions.size() == 1
                    && actions.get(0) instanceof RemoveSpecificPowerAction, "turn end expires retained discounts and draws");
            actions.clear();
            power.onUseCard(skill, null);
            power.onUseCard(skill, null);
            check(actions.isEmpty(), "no draw while removal is queued");
            player.powers.clear();

            QuietPower latePower = new QuietPower(player);
            latePower.discountSkill(skill);
            check(skill.costForTurn == 0, "a later application may discount a used card again");
            latePower.atEndOfRound();
            check(latePower.amount == 0 && skill.costForTurn == 2,
                    "effect created by an end-of-turn thread cannot leak into the next round");
            actions.clear();

            player.hand.clear();
            player.drawPile.clear();
            player.drawPile.addToTop(existing);
            new DrawNonSkillAction(player, 1).update();
            check(player.hand.isEmpty() && player.drawPile.contains(existing), "no match: no substitute or reshuffle");
            for (AbstractCard nonSkill : nonSkills) { player.drawPile.addToTop(nonSkill); }
            DrawNonSkillAction drawAll = new DrawNonSkillAction(player, 20);
            drawAll.update();
            drawAll.update();
            check(player.hand.size() == 8 && player.drawPile.size() == 1,
                    "all non-Skill types eligible, draws bounded by matches and action resolves once");
            player.hand.addToTop(probe(AbstractCard.CardType.SKILL));
            player.hand.addToTop(probe(AbstractCard.CardType.SKILL));
            AbstractCard overflow = probe(AbstractCard.CardType.ATTACK);
            player.drawPile.addToTop(overflow);
            new DrawNonSkillAction(player, 1).update();
            check(player.hand.size() == 10 && player.discardPile.contains(overflow) && player.fullHandDialogs == 1,
                    "full hand follows native targeted draw rule");
        } finally {
            AbstractDungeon.player = original;
            AbstractDungeon.shuffleRng = rng;
            AbstractDungeon.getCurrRoom().souls = souls;
            AbstractDungeon.actionManager = new GameActionManager();
        }
        System.out.println("static_pulse_ok");
    }

    private static AbstractCard probe(AbstractCard.CardType type) {
        AbstractCard card = new BootThread();
        card.type = type;
        card.cost = card.costForTurn = 2;
        card.exhaust = false;
        return card;
    }

    private static class QuietPower extends StaticPulsePower {
        QuietPower(AbstractPlayer player) { super(player); }
        @Override public void flash() { }
    }

    private static class TestPlayer extends PtilopsisCharacter {
        int fullHandDialogs;
        private TestPlayer() { super("static-pulse-test"); }
        @Override public void createHandIsFullDialog() { this.fullHandDialogs++; }
    }

    private static void check(boolean condition, String message) {
        if (!condition) { throw new AssertionError(message); }
    }
}
