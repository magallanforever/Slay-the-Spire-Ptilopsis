package Ptilopsis.threads;

import Ptilopsis.cards.Astgenne;
import Ptilopsis.cards.Dorothy;
import Ptilopsis.cards.Memcpy;
import Ptilopsis.cards.ProtocolConcurrency;
import Ptilopsis.cards.ThreadEffectCard;
import Ptilopsis.cards.ThreadEffectCard.Effect;
import Ptilopsis.patches.ThreadOrbPatches;
import Ptilopsis.powers.BigConstantPower;
import Ptilopsis.powers.MasterTheoremPower;
import Ptilopsis.threads.effects.CardThreadFunction;
import Ptilopsis.threads.effects.ResonanceDeviceThreadEffect;
import Ptilopsis.threads.effects.ScorchedEarthThreadEffect;
import Ptilopsis.ui.ThreadPreview;
import basemod.ReflectionHacks;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.cards.CardQueueItem;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.helpers.PowerTip;
import com.megacrit.cardcrawl.monsters.AbstractMonster;
import com.megacrit.cardcrawl.powers.FocusPower;
import com.megacrit.cardcrawl.powers.StrengthPower;
import com.megacrit.cardcrawl.powers.VulnerablePower;
import com.megacrit.cardcrawl.powers.WeakPower;
import com.megacrit.cardcrawl.random.Random;
import com.megacrit.cardcrawl.rooms.AbstractRoom;

final class SecondRhineLabGoldCardTest extends RhineLabCombat {
    private SecondRhineLabGoldCardTest() throws Exception { }

    static void run() throws Exception {
        try (SecondRhineLabGoldCardTest test = new SecondRhineLabGoldCardTest()) {
            check(!test.player.getStartingDeck().contains(Dorothy.ID)
                    && !test.player.getStartingDeck().contains(Astgenne.ID), "rares stay out of the starting deck");
            test.checkDorothy(false);
            test.checkDorothy(true);
            test.checkResonanceWithPowers();
            test.checkMemcpy();
            test.checkAstgenne(false);
            test.checkAstgenne(true);
        }
        System.out.println("second_rhine_lab_gold_cards_ok");
    }

    private void checkDorothy(boolean upgraded) throws Exception {
        ProbeEnemy first = enemy(true);
        ProbeEnemy second = enemy(true);
        ProbeEnemy halfDead = enemy(false);
        reset(3, first, halfDead, second);
        Dorothy card = new Dorothy();
        if (upgraded) {
            card.upgrade();
            card.upgrade();
        }
        int constructs = upgraded ? 2 : 1;
        check(card.cost == 1 && !card.exhaust && card.target == AbstractCard.CardTarget.SELF
                && card.type == AbstractCard.CardType.SKILL && card.rarity == AbstractCard.CardRarity.RARE
                && card.baseMagicNumber == constructs, "Dorothy card settings");
        play(card, null);
        check(ThreadNetwork.fixedThreadCount(this.player) == 0 && actions().actions.size() == constructs,
                "Dorothy queues one construction action per device");
        drain();
        check(ThreadNetwork.fixedThreadCount(this.player) == constructs && first.hits + second.hits == 0,
                "Dorothy constructs exactly the requested devices without attacking");
        for (int i = 0; i < constructs; i++) {
            ThreadOrb orb = (ThreadOrb) this.player.orbs.get(i);
            check(orb.name.equals("Resonance Device") && !orb.isMutable(), "constructed orb is a fixed device");
            orb.onEndOfTurn();
        }
        check(actions().cardQueue.isEmpty(), "turn end queues no resonance pulses");

        ProtocolConcurrency autoplay = new ProtocolConcurrency();
        autoplay.isInAutoplay = true;
        play(autoplay, null);
        drain();
        check(first.hits + second.hits == 0, "autoplayed Protocol Concurrency triggers neither card play nor turn end pulses");
        ThreadOrbPatches.PlayCard.Prefix(this.player, new ThreadEffectCard(Effect.RESONANCE_PULSE, 3));
        check(actions().cardQueue.isEmpty(), "purge-only effect cards also do not trigger pulses");

        play(new ProtocolConcurrency(), null);
        assertTokens(constructs, "Ptilopsis:ResonancePulse", AbstractCard.CardTarget.ENEMY, 3);
        int expectedFirstHits = 0;
        Random expectedTargets = new Random(RANDOM_SEED);
        for (int i = 0; i < constructs; i++) {
            if (expectedTargets.random(0, 1) == 0) {
                expectedFirstHits++;
            }
        }
        drain();
        check(first.hits == expectedFirstHits && second.hits == constructs - expectedFirstHits && halfDead.hits == 0,
                "each device fires once with the native random living target selector");
        check(first.currentHealth == HEALTH - 3 * first.hits && second.currentHealth == HEALTH - 3 * second.hits,
                "every pulse deals exactly 3 damage without recursively triggering either device");
    }

    private void checkResonanceWithPowers() throws Exception {
        ProbeEnemy first = enemy(true);
        ProbeEnemy second = enemy(true);
        reset(1, first, second);
        ResonanceDeviceThreadEffect effect = new ResonanceDeviceThreadEffect();
        this.network.installReadOnly(effect);
        ThreadPreview preview = new ThreadPreview(effect, false);
        assertPreview(preview, 3, 12, 5);
        this.network.triggerLeftmostDestructEffect();
        assertTokens(1, "Ptilopsis:ResonanceRelease", AbstractCard.CardTarget.ALL_ENEMY, 12);
        drain();
        check(first.currentHealth == HEALTH - 12 && second.currentHealth == HEALTH - 12, "base release deals 12 to all");
        check(theorem(first) == 5 && theorem(second) == 5, "base release applies 5 theorem to all");

        this.player.powers.add(new FocusPower(this.player, 2));
        this.player.powers.add(new BigConstantPower(this.player));
        assertPreview(preview, 5, 14, 14);
        this.player.powers.add(new StrengthPower(this.player, 3));
        this.player.powers.add(new WeakPower(this.player, 1, false));
        first.powers.add(new VulnerablePower(first, 1, false));
        second.powers.add(new VulnerablePower(second, 1, false));
        play(new ProtocolConcurrency(), null);
        drain();
        check(first.currentHealth + second.currentHealth == 2 * (HEALTH - 12) - 9,
                "pulse applies Strength, Weak and Vulnerable after Focus exactly once");

        int firstHealth = first.currentHealth;
        int secondHealth = second.currentHealth;
        check(this.network.destructLeftmost(), "destruction removes the device");
        assertTokens(1, "Ptilopsis:ResonanceRelease", AbstractCard.CardTarget.ALL_ENEMY, 12);
        check(actions().cardQueue.get(0).card.baseMagicNumber == 5, "release keeps its fixed base theorem amount");
        drain();
        check(first.currentHealth == firstHealth - 19 && second.currentHealth == secondHealth - 19,
                "release applies native damage modifiers after adding Focus once");
        check(theorem(first) == 19 && theorem(second) == 19,
                "release adds (5 + 2 Focus) x 2 Big Constant to the previous 5 stacks");
    }

    private void checkMemcpy() throws Exception {
        ProbeEnemy enemy = enemy(true);
        reset(2, enemy);
        play(new Dorothy(), null);
        drain();
        play(new Memcpy(), enemy);
        drain();
        check(ThreadNetwork.fixedThreadCount(this.player) == 2 && enemy.currentHealth == HEALTH - 10,
                "Memcpy hits for 7, triggers the existing device once and copies it into the open slot");
        ThreadFunction original = ReflectionHacks.getPrivate(this.player.orbs.get(0), ThreadOrb.class, "function");
        ThreadFunction copy = ReflectionHacks.getPrivate(this.player.orbs.get(1), ThreadOrb.class, "function");
        check(copy instanceof ResonanceDeviceThreadEffect && copy != original, "Memcpy installs a fresh device function");
        play(new ProtocolConcurrency(), null);
        drain();
        check(enemy.currentHealth == HEALTH - 16, "the copied and original devices both respond to subsequent plays");
    }

    private void checkAstgenne(boolean upgraded) throws Exception {
        ProbeEnemy first = enemy(true);
        ProbeEnemy second = enemy(true);
        reset(4, first, second);
        Astgenne card = new Astgenne();
        if (upgraded) {
            card.upgrade();
            card.upgrade();
        }
        int base = upgraded ? 14 : 10;
        int bonus = upgraded ? 4 : 3;
        check(card.cost == 2 && !card.exhaust && card.target == AbstractCard.CardTarget.ALL_ENEMY
                && card.type == AbstractCard.CardType.ATTACK && card.rarity == AbstractCard.CardRarity.RARE
                && card.baseDamage == base && card.baseMagicNumber == bonus,
                "Astgenne card settings");
        check(ThreadNetwork.fixedThreadCount(null) == 0, "a missing player has no fixed threads");
        this.network.createEmptyMutableSlot();
        this.network.installNewMutable(new CardThreadFunction(new ProtocolConcurrency()));
        check(ThreadNetwork.fixedThreadCount(this.player) == 0, "empty and mounted mutable threads do not count");
        card.applyPowers();
        check(card.damage == base && !card.isDamageModified, "zero-thread preview uses base damage");
        play(card, null);
        drain();
        check(first.hits == 2 && second.hits == 2 && first.currentHealth == HEALTH - 2 * base
                && second.currentHealth == HEALTH - 2 * base, "zero fixed threads deal two hits at base damage");

        this.player.hand.addToHand(card);
        this.network.installReadOnly(new ScorchedEarthThreadEffect(false));
        check(card.damage == base + bonus, "channeling a fixed thread updates the hand preview");
        this.network.installReadOnly(new ScorchedEarthThreadEffect(true));
        check(ThreadNetwork.fixedThreadCount(this.player) == 2, "only the two fixed threads count");
        check(card.damage == base + 2 * bonus && card.baseDamage == base && card.isDamageModified,
                "each fixed thread adds a bonus per hit without changing base damage");

        this.player.powers.add(new StrengthPower(this.player, 3));
        this.player.powers.add(new WeakPower(this.player, 1, false));
        first.powers.add(new VulnerablePower(first, 1, false));
        int raw = base + 2 * bonus + 3;
        int normal = (int) (raw * 0.75F);
        int vulnerable = (int) (raw * 0.75F * 1.5F);
        card.applyPowers();
        check(card.damage == normal && card.baseDamage == base, "hand preview uses native Strength and Weak");
        play(card, null);
        check(card.multiDamage[0] == vulnerable && card.multiDamage[1] == normal && card.baseDamage == base,
                "target calculation applies Vulnerable per enemy and restores base damage");
        drain();
        check(first.hits == 4 && second.hits == 4 && first.currentHealth == HEALTH - 2 * (base + vulnerable)
                && second.currentHealth == HEALTH - 2 * (base + normal), "both hits use the modified damage matrix");

        AbstractRoom room = AbstractDungeon.getCurrRoom();
        room.phase = AbstractRoom.RoomPhase.COMPLETE;
        try {
            card.applyPowers();
            check(card.damage == base && !card.isDamageModified, "outside combat the hand preview ignores old threads");
            AbstractDungeon.player = null;
            card.calculateCardDamage(null);
            check(card.damage == base && card.baseDamage == base, "damage calculation tolerates a missing player");
        } finally {
            AbstractDungeon.player = this.player;
            room.phase = AbstractRoom.RoomPhase.COMBAT;
        }
    }

    private static void assertPreview(ThreadPreview preview, int pulse, int release, int theorem) {
        PowerTip tip = preview.makeTips(0).get(0);
        check(tip.header.equals("Resonance Device") && tip.body.contains("Construct: None")
                && tip.body.contains("Function: Whenever you play a card manually, deal #y" + pulse + " damage")
                && !tip.body.contains("At turn end") && tip.body.contains("Destruct: Deal #y" + release + " damage")
                && tip.body.contains("Apply #y" + theorem + " Master Theorem"), "resonance hover timing and amounts match playback");
        check(actions().actions.isEmpty() && actions().cardQueue.isEmpty(), "hover does not queue any effects");
    }

    private static void assertTokens(int count, String id, AbstractCard.CardTarget target, int damage) {
        check(actions().cardQueue.size() == count, "expected " + count + " queued " + id + " cards");
        for (CardQueueItem item : actions().cardQueue) {
            AbstractCard card = item.card;
            check(card.cardID.equals(id) && card.target == target && card.baseDamage == damage
                    && card.type == AbstractCard.CardType.ATTACK && card.rarity == AbstractCard.CardRarity.SPECIAL
                    && card.freeToPlayOnce && card.purgeOnUse && item.randomTarget && item.autoplayCard,
                    "resonance queues the specified temporary attack with native random targeting");
        }
    }

    private static int theorem(AbstractMonster enemy) {
        return enemy.getPower(MasterTheoremPower.POWER_ID).amount;
    }
}
