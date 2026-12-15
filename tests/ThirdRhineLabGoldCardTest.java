package Ptilopsis.threads;

import Ptilopsis.cards.ColdBoot;
import Ptilopsis.cards.Hoolheyak;
import Ptilopsis.cards.Kristen;
import Ptilopsis.cards.Magallan;
import Ptilopsis.cards.Malloc;
import Ptilopsis.cards.Memcpy;
import Ptilopsis.cards.MemoryGuard;
import Ptilopsis.cards.Muelsyse;
import Ptilopsis.cards.Nasti;
import Ptilopsis.cards.ProtocolConcurrency;
import Ptilopsis.cards.RpPlusPlus;
import Ptilopsis.cards.ThreadEffectCard;
import Ptilopsis.cards.ThreadEffectCard.Effect;
import Ptilopsis.patches.RandomFormPatches;
import Ptilopsis.threads.effects.CardThreadFunction;
import Ptilopsis.threads.effects.LoneTrailThreadEffect;
import Ptilopsis.threads.effects.MedicalPulseThreadEffect;
import Ptilopsis.ui.ThreadPreview;
import basemod.ReflectionHacks;
import basemod.abstracts.AbstractCardModifier;
import basemod.patches.com.megacrit.cardcrawl.cards.AbstractCard.CardModifierPatches;
import com.evacipated.cardcrawl.modthespire.lib.SpireField;
import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.actions.common.DamageAllEnemiesAction;
import com.megacrit.cardcrawl.actions.common.DrawCardAction;
import com.megacrit.cardcrawl.actions.common.MakeTempCardInHandAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.cards.AbstractCard.CardRarity;
import com.megacrit.cardcrawl.cards.AbstractCard.CardTarget;
import com.megacrit.cardcrawl.cards.AbstractCard.CardType;
import com.megacrit.cardcrawl.cards.CardQueueItem;
import com.megacrit.cardcrawl.helpers.PowerTip;
import com.megacrit.cardcrawl.powers.FocusPower;
import com.megacrit.cardcrawl.powers.IntangiblePower;
import com.megacrit.cardcrawl.powers.StrengthPower;
import com.megacrit.cardcrawl.powers.VulnerablePower;
import com.megacrit.cardcrawl.powers.WeakPower;
import java.util.ArrayList;
import java.util.Arrays;

final class ThirdRhineLabGoldCardTest extends RhineLabCombat {
    private ThirdRhineLabGoldCardTest() throws Exception { }

    static void run() throws Exception {
        SpireField<ArrayList<AbstractCardModifier>> saved = CardModifierPatches.CardModifierFields.cardModifiers;
        try (ThirdRhineLabGoldCardTest test = new ThirdRhineLabGoldCardTest()) {
            CardModifierPatches.CardModifierFields.cardModifiers = CardInteractionTest.cardModifierField();
            test.checkHoolheyak();
            test.checkNasti();
            test.checkWrath();
            test.checkKristen();
            test.checkLeftmostAndMemcpy();
            test.checkRelease();
        } finally {
            CardModifierPatches.CardModifierFields.cardModifiers = saved;
        }
        System.out.println("third_rhine_lab_gold_cards_ok");
    }

    private void checkRare(AbstractCard card, int cost, CardType type, CardTarget target, boolean exhaust) {
        check(card.rarity == CardRarity.RARE && card.type == type && card.target == target
                && card.cost == cost && card.exhaust == exhaust && !player.getStartingDeck().contains(card.cardID),
                card.name + " properties and starting deck exclusion");
    }

    private void checkHoolheyak() throws Exception {
        Hoolheyak card = new Hoolheyak();
        for (int triggers = 1; triggers <= 2; triggers++) {
            ProbeEnemy first = enemy(true);
            ProbeEnemy second = enemy(true);
            reset(2, first, second);
            network.installReadOnly(new MedicalPulseThreadEffect("Pulse", 3, 6));
            network.installReadOnly(new MedicalPulseThreadEffect("Pulse+", 4, 8));
            int damage = triggers == 1 ? 12 : 16;
            checkRare(card, 2, CardType.ATTACK, CardTarget.ALL_ENEMY, false);
            check(card.baseDamage == damage && card.baseMagicNumber == triggers, "Ho'olheyak upgrade values");
            play(card, null);
            check(actions().actions.size() == 1 + triggers && actions().actions.get(0) instanceof DamageAllEnemiesAction,
                    "one area hit precedes all thread commands");
            drainActions();
            check(first.currentHealth == HEALTH - damage && second.currentHealth == HEALTH - damage,
                    "Ho'olheyak deals the listed damage to both enemies");
            check(actions().cardQueue.size() == 2 * triggers, "each command queues both functions");
            drain();
            int remaining = HEALTH - damage - 7 * triggers;
            check(first.currentHealth == remaining && second.currentHealth == remaining
                    && first.hits == 1 + 2 * triggers && second.hits == first.hits
                    && ThreadNetwork.fixedThreadCount(player) == 2, "both functions play once per trigger");
            card.upgrade();
            card.upgrade();
        }

        ProbeEnemy enemy = enemy(true);
        reset(1, enemy);
        network.installNewMutable(new CardThreadFunction(card));
        play(new ProtocolConcurrency(), null);
        drain();
        check(enemy.hits == 1 && enemy.currentHealth == HEALTH - 16,
                "a mounted Ho'olheyak cannot recursively replay itself");
    }

    private void checkNasti() throws Exception {
        reset(0, enemy(true));
        Nasti card = new Nasti();
        Kristen power = new Kristen();
        Hoolheyak attack = new Hoolheyak();
        attack.upgrade();
        AbstractCard purged = new MemoryGuard();
        purged.purgeOnUse = true;
        AbstractCard automatic = new ProtocolConcurrency();
        automatic.isInAutoplay = true;
        AbstractCard token = new ThreadEffectCard(Effect.LONE_TRAIL, 1);
        token.purgeOnUse = false; // Test the type check independently of the usual purge flag.
        actions().cardsPlayedThisTurn.addAll(Arrays.asList(new MemoryGuard(), power, purged, attack,
                new Nasti(), automatic, null, token, card));

        checkRare(card, 1, CardType.SKILL, CardTarget.SELF, true);
        checkCopies(card, attack);
        card.upgrade();
        card.upgrade();
        checkRare(card, 1, CardType.SKILL, CardTarget.SELF, true);
        checkCopies(card, power, attack);
        check(!attack.exhaust && attack.cost == 2 && !power.exhaust && power.cost == 3,
                "Nasti leaves both originals unchanged");

        actions().cardsPlayedThisTurn.clear();
        Magallan only = new Magallan();
        actions().cardsPlayedThisTurn.addAll(Arrays.asList(only, card, purged, token));
        checkCopies(card, only);
        actions().cardsPlayedThisTurn.remove(only);
        checkCopies(card);
        actions().cardsPlayedThisTurn.clear();
        checkCopies(card);
    }

    private void checkCopies(Nasti card, AbstractCard... expected) throws Exception {
        play(card, null);
        check(actions().actions.size() == 1, "Nasti reads history in one action");
        AbstractGameAction copyAction = actions().actions.remove(0);
        copyAction.update();
        copyAction.update();
        check(copyAction.isDone && actions().actions.size() == expected.length, "copy only eligible recent cards once");
        for (AbstractCard original : expected) {
            AbstractGameAction insert = actions().actions.remove(0);
            check(insert instanceof MakeTempCardInHandAction && insert.amount == 1, "each copy enters hand once");
            AbstractCard template = ReflectionHacks.getPrivate(insert, MakeTempCardInHandAction.class, "c");
            check(template != original && template.cardID.equals(original.cardID) && template.upgraded == original.upgraded
                    && template.baseDamage == original.baseDamage, "copy the selected card's combat stats in play order");
            CardInteractionTest.assertDiscountedExhaust(template);
            AbstractCard copy = CardInteractionTest.makeHandCard(insert);
            // Run the same BaseMod hook the native hand action gets in a patched game.
            CardModifierPatches.CardModifierStatEquivalentCopyModifiers.Insert(template, copy);
            copy.resetAttributes();
            copy.triggerWhenDrawn();
            copy.applyPowers();
            CardInteractionTest.assertDiscountedExhaust(copy);
            if (original.type == CardType.POWER) {
                check(copy.type == CardType.POWER && RandomFormPatches.dispositionType(copy, true) == CardType.SKILL,
                        "a copied Power still plays as a Power and takes the Exhaust branch");
            }
        }
        player.cardInUse = null;
    }

    private void checkKristen() throws Exception {
        Kristen card = new Kristen();
        for (int initial : new int[] {2, 3}) {
            ProbeEnemy first = enemy(true);
            ProbeEnemy second = enemy(true);
            reset(0, first, second);
            checkRare(card, initial == 2 ? 3 : 2, CardType.POWER, CardTarget.SELF, false);
            play(card, null);
            drainActions();
            check(player.maxOrbs == 3 && player.orbs.size() == 3 && ThreadNetwork.fixedThreadCount(player) == 1
                    && focus() == initial && actions().cardQueue.isEmpty(), "gain slots and Focus before a silent construction");
            ThreadOrb orb = (ThreadOrb) player.orbs.get(0);
            ThreadFunction function = functionAt(0);
            check(function instanceof LoneTrailThreadEffect && !orb.isMutable() && orb.name.equals("Lone Trail"),
                    "Kristen constructs one fixed Lone Trail");
            ThreadPreview preview = new ThreadPreview(function, false);
            checkPreview(preview, 30 + initial);
            checkPreview(preview, 30 + initial);
            check(first.hits + second.hits == 0 && player.energyGained == 0 && focus() == initial,
                    "repeated hovering has no combat effects");

            if (card.upgraded) {
                play(new ProtocolConcurrency(), null);
                drainActions();
            } else {
                orb.onEndOfTurn();
            }
            AbstractCard token = loneTrailToken(false);
            check(token.magicNumber == 1 && token != function.makePreviewCards().get(0),
                    "the function uses a fresh template and Focus never scales its Focus gain");
            drain();
            check(focus() == initial + 1 && player.energyGained == 2 && first.hits == 1 && second.hits == 1
                    && first.currentHealth == HEALTH - 30 - focus() && first.currentHealth == second.currentHealth
                    && player.orbs.get(0) == orb && functionAt(0) == function,
                    "a leftmost Lone Trail releases once without removing itself or replaying its function");
            checkPreview(preview, 30 + focus());
            card.upgrade();
            card.upgrade();
        }
    }

    private void checkLeftmostAndMemcpy() throws Exception {
        ProbeEnemy enemy = enemy(true);
        reset(2, enemy);
        network.installReadOnly(new LoneTrailThreadEffect());
        network.installReadOnly(new MedicalPulseThreadEffect("Other", 3, 6));
        ThreadOrb other = (ThreadOrb) player.orbs.get(1);
        player.orbs.get(0).onEndOfTurn();
        drain();
        check(player.orbs.get(1) == other && !other.isEmpty() && enemy.hits == 1 && enemy.currentHealth == HEALTH - 7
                && focus() == 1 && player.energyGained == 0, "trigger only the other leftmost release and keep its slot");

        reset(2, enemy);
        network.installReadOnly(new LoneTrailThreadEffect());
        play(new Memcpy(), enemy);
        drain();
        check(ThreadNetwork.fixedThreadCount(player) == 2 && functionAt(1) instanceof LoneTrailThreadEffect
                && functionAt(0) != functionAt(1), "Memcpy creates an independent Lone Trail");
        play(new ProtocolConcurrency(), null);
        drainActions();
        check(actions().cardQueue.size() == 2, "both functions respond to Protocol Concurrency");
        AbstractCard original = actions().cardQueue.get(0).card;
        AbstractCard copy = actions().cardQueue.get(1).card;
        check(!ThreadCardPlayback.Origin.ancestors.get(original).equals(ThreadCardPlayback.Origin.ancestors.get(copy)),
                "the two playback instances have distinct origins");
        int hits = enemy.hits;
        drain();
        check(focus() == 2 && player.energyGained == 4 && enemy.hits == hits + 2
                && ThreadNetwork.fixedThreadCount(player) == 2, "each copy releases the leftmost thread exactly once");
    }

    private void checkRelease() throws Exception {
        ProbeEnemy first = enemy(true);
        ProbeEnemy second = enemy(true);
        reset(1, first, second);
        LoneTrailThreadEffect effect = new LoneTrailThreadEffect();
        network.installReadOnly(effect);
        ThreadPreview preview = new ThreadPreview(effect, false);
        checkPreview(preview, 30);
        network.triggerLeftmostDestructEffect();
        AbstractCard release = loneTrailToken(true);
        check(release.baseDamage == 30 && release != effect.makeDestructPreviewCards().get(0),
                "release queues a fresh area attack with the original base damage");
        drain();
        check(first.currentHealth == HEALTH - 30 && second.currentHealth == HEALTH - 30 && player.energyGained == 2,
                "unmodified release hits all for 30 and grants two energy");

        player.powers.add(new FocusPower(player, 3));
        player.powers.add(new StrengthPower(player, 3));
        player.powers.add(new WeakPower(player, 1, false));
        first.powers.add(new VulnerablePower(first, 1, false));
        checkPreview(preview, 27);
        check(network.destructLeftmost() && ThreadNetwork.threadCount(player) == 0, "actual destruction removes Lone Trail");
        check(loneTrailToken(true).baseDamage == 30, "hover calculations do not change the replay base");
        drain();
        check(first.currentHealth == HEALTH - 30 - 40 && second.currentHealth == HEALTH - 30 - 27
                && focus() == 3 && player.energyGained == 4,
                "Focus applies once before Strength, Weak and target Vulnerable, with no extra Focus on release");
    }

    private ThreadFunction functionAt(int slot) {
        return ReflectionHacks.getPrivate(player.orbs.get(slot), ThreadOrb.class, "function");
    }

    private int focus() {
        return player.getPower(FocusPower.POWER_ID).amount;
    }

    private static AbstractCard loneTrailToken(boolean release) {
        check(actions().cardQueue.size() == 1, "exactly one Lone Trail card is queued");
        CardQueueItem item = actions().cardQueue.get(0);
        AbstractCard card = item.card;
        check(card instanceof ThreadEffectCard && card.rarity == CardRarity.SPECIAL
                && card.cardID.equals(release ? "Ptilopsis:LoneTrailRelease" : "Ptilopsis:LoneTrail")
                && card.type == (release ? CardType.ATTACK : CardType.SKILL)
                && card.target == (release ? CardTarget.ALL_ENEMY : CardTarget.SELF)
                && item.autoplayCard && card.freeToPlayOnce && card.purgeOnUse,
                "Lone Trail uses a free temporary effect card");
        return card;
    }

    private static void checkPreview(ThreadPreview preview, int damage) {
        PowerTip tip = preview.makeTips(0).get(0);
        check(tip.header.equals("Lone Trail") && tip.body.contains("Construct: None")
                && tip.body.contains("Function: At turn end:") && tip.body.contains("leftmost Thread")
                && tip.body.contains("Gain #y1 Focus") && tip.body.contains("Destruct: Deal #y" + damage + " damage")
                && tip.body.contains("[E] [E]") && !tip.body.contains("ptilopsis:")
                && actions().actions.isEmpty() && actions().cardQueue.isEmpty(), "Lone Trail preview: " + tip.body);
    }

    private void checkWrath() throws Exception {
        ProbeEnemy target = enemy(true);
        reset(0, target, enemy(true));
        player.powers.add(new StrengthPower(player, 9));
        RpPlusPlus card = new RpPlusPlus();
        for (int multiplier : new int[] {12, 16}) {
            checkRare(card, 2, CardType.SKILL, CardTarget.ENEMY, false);
            check(card.name.equals(multiplier == 12 ? "RP++" : "RP++++") && card.baseMagicNumber == multiplier,
                    "RP++ adds exactly two plus signs on upgrade");
            wrath(card, target, new ColdBoot(), 0);
            wrath(card, target, new Malloc(), 0);
            AbstractCard unplayable = new MemoryGuard();
            unplayable.cost = unplayable.costForTurn = -2;
            wrath(card, target, unplayable, 0);
            wrath(card, target, new Kristen(), 3 * multiplier);
            wrath(card, target, new Magallan(), 18 * multiplier);
            wrath(card, target, new Muelsyse(), 15 * multiplier);
            Magallan discounted = new Magallan();
            discounted.setCostForTurn(2);
            wrath(card, target, discounted, 2 * multiplier);
            Muelsyse changing = new Muelsyse();
            actions().cardsPlayedThisCombat.addAll(Arrays.asList(new MemoryGuard(), card, card));
            wrath(card, target, changing, 12 * multiplier);
            actions().cardsPlayedThisCombat.clear();
            wrath(card, target, null, 0);
            target.powers.add(new VulnerablePower(target, 1, false));
            wrath(card, target, new Magallan(), 18 * multiplier * 3 / 2);
            wrath(card, target, new Muelsyse(), 15 * multiplier * 3 / 2);
            target.powers.add(new IntangiblePower(target, 1));
            wrath(card, target, new Kristen(), 1);
            target.powers.clear();
            card.upgrade();
            card.upgrade();
        }

        target.isEscaping = true;
        wrath(card, target, new Kristen(), 0);
        target.isEscaping = false;
        target.isDead = true;
        wrath(card, target, new Kristen(), 0);
        target.isDead = false;
        player.isDead = true;
        wrath(card, target, new Kristen(), 0);
        player.isDead = false;
        player.hand.clear();
        player.drawPile.addToTop(new Kristen());
        play(card, null);
        drain();
        check(player.hand.size() == 1 && target.hits == 0, "a missing target still allows the draw");
    }

    private void wrath(RpPlusPlus card, ProbeEnemy target, AbstractCard drawn, int expected) {
        player.hand.clear();
        target.hits = 0;
        target.currentHealth = target.maxHealth = 1000;
        if (drawn != null) { player.drawPile.addToTop(drawn); }
        play(card, target);
        check(actions().actions.size() == 1 && actions().actions.get(0) instanceof DrawCardAction
                && actions().actions.get(0).amount == 1, "damage waits for the native draw");
        drain();
        check(player.drawPile.isEmpty() && (drawn == null ? player.hand.isEmpty() : player.hand.contains(drawn)),
                "draw the actual top card, if present");
        int damage = 1000 - target.currentHealth;
        check(target.hits == (expected == 0 ? 0 : 1) && damage == expected,
                card.name + " drawing " + (drawn == null ? "nothing" : drawn.name)
                        + " expected " + expected + " damage, got " + damage);
    }
}
