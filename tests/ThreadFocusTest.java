package Ptilopsis.threads;

import Ptilopsis.actions.ApplyMasterTheoremAction;
import Ptilopsis.cards.MemoryGuard;
import Ptilopsis.cards.NeuralStrike;
import Ptilopsis.cards.ThreadEffectCard;
import Ptilopsis.cards.ThreadEffectCard.Effect;
import Ptilopsis.patches.CalcificationBlockPatch;
import Ptilopsis.threads.effects.CalcificationThreadEffect;
import Ptilopsis.threads.effects.CardThreadFunction;
import Ptilopsis.threads.effects.EmergencyOverloadThreadEffect;
import Ptilopsis.threads.effects.GradientDescentThreadEffect;
import Ptilopsis.threads.effects.GuardThreadEffect;
import Ptilopsis.threads.effects.LoneTrailThreadEffect;
import Ptilopsis.threads.effects.MedicalPulseThreadEffect;
import Ptilopsis.threads.effects.MeeboThreadEffect;
import Ptilopsis.threads.effects.OfflineThreadEffect;
import Ptilopsis.threads.effects.ScorchedEarthThreadEffect;
import Ptilopsis.ui.ThreadPreview;
import basemod.ReflectionHacks;
import basemod.helpers.CardPowerTip;
import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.actions.GameActionManager;
import com.megacrit.cardcrawl.actions.common.ApplyPowerAction;
import com.megacrit.cardcrawl.actions.common.DamageAction;
import com.megacrit.cardcrawl.actions.common.DamageAllEnemiesAction;
import com.megacrit.cardcrawl.actions.common.GainBlockAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.cards.DamageInfo;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.map.MapRoomNode;
import com.megacrit.cardcrawl.monsters.AbstractMonster;
import com.megacrit.cardcrawl.monsters.exordium.JawWorm;
import com.megacrit.cardcrawl.powers.AbstractPower;
import com.megacrit.cardcrawl.powers.DexterityPower;
import com.megacrit.cardcrawl.powers.FocusPower;
import com.megacrit.cardcrawl.powers.FrailPower;
import com.megacrit.cardcrawl.powers.StrengthPower;
import com.megacrit.cardcrawl.powers.VulnerablePower;
import com.megacrit.cardcrawl.powers.WeakPower;
import com.megacrit.cardcrawl.rooms.AbstractRoom;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

final class ThreadFocusTest {
    private final AbstractPlayer player;
    private final AbstractMonster enemy;
    private final FocusPower focus;
    private final List<AbstractGameAction> actions;

    private ThreadFocusTest(AbstractPlayer player, AbstractMonster enemy) {
        this.player = player;
        this.enemy = enemy;
        this.focus = new FocusPower(player, 0);
        this.actions = AbstractDungeon.actionManager.actions;
        player.powers.add(this.focus);
    }

    static void run(AbstractPlayer player) throws Exception {
        List<AbstractMonster> monsters = AbstractDungeon.getMonsters().monsters;
        List<AbstractMonster> savedMonsters = new ArrayList<>(monsters);
        List<AbstractPower> savedPowers = new ArrayList<>(player.powers);
        GameActionManager savedManager = AbstractDungeon.actionManager;
        AbstractMonster enemy = liveEnemy();
        AbstractMonster other = liveEnemy();
        monsters.clear();
        monsters.addAll(Arrays.asList(enemy, other));
        player.powers.clear();
        AbstractDungeon.actionManager = new GameActionManager();
        try {
            ThreadFocusTest test = new ThreadFocusTest(player, enemy);
            test.checkFixed(new MedicalPulseThreadEffect("Medical Instruction", 3, 6), -1, 3, 6);
            test.checkFixed(new ScorchedEarthThreadEffect(false), -1, 6, 12);
            test.checkFixed(new MeeboThreadEffect(), -1, 4, 14);
            test.checkFixed(new LoneTrailThreadEffect(), -1, -1, 30);
            test.checkFixed(new GuardThreadEffect("Read-Only Thread", 3, 1), 3, 3, -1);
            test.checkFixed(new CalcificationThreadEffect(true), -1, 5, -1);
            test.checkFixed(new EmergencyOverloadThreadEffect("Emergency Overload", 15), 15, -1, -1);
            test.checkFixed(new OfflineThreadEffect("Offline", Collections.emptyList(), 4), -1, -1, 4);
            test.checkTheorem();
            test.checkUtilityEffects();
            test.checkNativeModifiers();
            test.checkMutableThread();
            test.checkOutsideCombat();
        } finally {
            monsters.clear();
            monsters.addAll(savedMonsters);
            player.powers.clear();
            player.powers.addAll(savedPowers);
            AbstractDungeon.actionManager = savedManager;
        }
        System.out.println("thread_focus_ok");
    }

    private static AbstractMonster liveEnemy() throws InstantiationException {
        AbstractMonster monster = ThreadCombatTest.bare(JawWorm.class);
        monster.powers = new ArrayList<>();
        monster.currentHealth = monster.maxHealth = 100;
        return monster;
    }

    private void checkFixed(ThreadFunction thread, int constructBase, int functionBase, int destructBase) {
        ThreadPreview hover = new ThreadPreview(thread, false);
        List<List<AbstractCard>> templates = Arrays.asList(thread.makeConstructPreviewCards(),
                thread.makePreviewCards(), thread.makeDestructPreviewCards());
        int[] bases = {constructBase, functionBase, destructBase};
        for (int phase = 0; phase < bases.length; phase++) {
            if (bases[phase] < 0) { continue; }
            int base = bases[phase];
            AbstractCard token = ThreadCardPlayback.copyTemplate(templates.get(phase).get(0));
            int[] focuses = {2, -1, -20, -40, 0};
            int[] outputs = {base + 2, base - 1, Math.max(0, base - 20), 0, base};
            for (int i = 0; i < focuses.length; i++) {
                this.focus.amount = focuses[i];
                int expected = outputs[i];
                String label = thread.getDisplayName() + " phase " + phase + " with Focus " + focuses[i];
                String tip = hover.makeTips(0).get(0).body.split(" NL ")[phase];
                check(tip.contains("#y" + expected + " "), label + ": preview was " + tip);

                // Match the native player calculation immediately before use().
                token.calculateCardDamage(null);
                token.use(this.player, null);
                if (token.target == AbstractCard.CardTarget.ALL_ENEMY) {
                    checkAreaDamage(expected, expected);
                } else {
                    int count = thread instanceof EmergencyOverloadThreadEffect ? 2 : 1;
                    equal(expected, token.baseBlock, label + ": base Block");
                    equal(count, this.actions.size(), label + ": Block action count");
                    for (AbstractGameAction action : this.actions) {
                        check(action instanceof GainBlockAction && action.amount == expected, label + ": Block amount");
                    }
                }
                this.actions.clear();
            }
        }
    }

    private void checkTheorem() {
        ThreadFunction gradient = new GradientDescentThreadEffect("Gradient Descent", 4);
        ThreadPreview hover = new ThreadPreview(gradient, false);
        AbstractCard single = gradient.makePreviewCards().get(0);
        AbstractCard all = gradient.makeDestructPreviewCards().get(0);
        for (int[] scenario : new int[][] {{3, 7}, {-1, 3}, {-9, 0}}) {
            this.focus.amount = scenario[0];
            String[] phases = hover.makeTips(0).get(0).body.split(" NL ");
            for (int phase : new int[] {1, 2}) {
                check(phases[phase].contains("#y" + scenario[1] + " "), "Gradient hover applies Focus once");
            }
            checkTheoremOutput(single, this.enemy, 1, scenario[1]);
            checkTheoremOutput(all, null, 2, scenario[1]);
        }
    }

    private void checkTheoremOutput(AbstractCard card, AbstractMonster target, int targets, int stacks) {
        card.calculateCardDamage(target);
        card.use(this.player, target);
        equal(4, card.magicNumber, "Gradient token passes the original stacks to the action");
        equal(targets, this.actions.size(), "Gradient queues one application per target");
        List<AbstractGameAction> queued = new ArrayList<>(this.actions);
        this.actions.clear();
        for (AbstractGameAction action : queued) {
            check(action instanceof ApplyMasterTheoremAction, "Gradient uses the shared stack application");
            action.update();
            equal(stacks == 0 ? 0 : 1, this.actions.size(), "Gradient skips zero applications");
            if (stacks > 0) {
                AbstractGameAction apply = this.actions.remove(0);
                check(apply instanceof ApplyPowerAction && apply.target == action.target, "Gradient applies to the original target");
                equal(stacks, apply.amount, "Gradient resolves Focus exactly once");
            }
        }
    }

    private void checkUtilityEffects() {
        CalcificationThreadEffect calcium = new CalcificationThreadEffect(false);
        this.player.orbs.add(new ThreadOrb(false, calcium));
        try {
            for (int amount : new int[] {3, -9}) {
                this.focus.amount = amount;
                for (Effect effect : new Effect[] {Effect.DRAW, Effect.RECOVER, Effect.DOUBLE_BLOCK,
                        Effect.OVERLOAD_DISCARD, Effect.OVERLOAD_DRAW}) {
                    AbstractCard card = new ThreadEffectCard(effect, 2);
                    card.applyPowers();
                    check(card.baseDamage == 0 && card.baseBlock == 0 && card.magicNumber == 2,
                            effect + " keeps its utility effect with Focus " + amount);
                }
                int[] block = {5};
                CalcificationBlockPatch.Prefix(this.player, block);
                equal(6, block[0], "Calcification's passive adds exactly 1 Block");
            }
        } finally {
            this.player.orbs.remove(this.player.orbs.size() - 1);
        }
    }

    private void checkNativeModifiers() {
        this.player.powers.add(new StrengthPower(this.player, 2));
        this.player.powers.add(new DexterityPower(this.player, 2));
        WeakPower weak = new WeakPower(this.player, 1, false);
        FrailPower frail = new FrailPower(this.player, 1, false);
        this.player.powers.add(weak);
        this.player.powers.add(frail);
        this.enemy.powers.add(new VulnerablePower(this.enemy, 1, false));
        AbstractCard damage = new ThreadEffectCard(Effect.PULSE, 3);
        AbstractCard block = new ThreadEffectCard(Effect.GUARD, 3);
        for (int[] scenario : new int[][] {{3, 6, 9, 6, 6}, {-9, 0, 2, 1, 1}}) {
            this.focus.amount = scenario[0];
            damage.calculateCardDamage(null);
            equal(scenario[1], damage.baseDamage, "Focus modifies the base before native damage powers");
            damage.use(this.player, null);
            checkAreaDamage(scenario[2], scenario[3]);
            this.actions.clear();
            block.calculateCardDamage(null);
            equal(scenario[1], block.baseBlock, "Focus modifies the base before native Block powers");
            block.use(this.player, null);
            AbstractGameAction gain = this.actions.remove(0);
            check(gain instanceof GainBlockAction && gain.amount == scenario[4], "Dexterity and Frail apply after Focus");
        }
        this.player.powers.remove(weak);
        this.player.powers.remove(frail);
        this.enemy.powers.clear();
    }

    private void checkMutableThread() {
        CardThreadFunction mounted = new CardThreadFunction(Arrays.asList(new NeuralStrike(), new MemoryGuard()));
        ThreadPreview hover = new ThreadPreview(mounted, true);
        List<AbstractCard> cards = mounted.makePreviewCards();
        for (int amount : new int[] {3, -9}) {
            this.focus.amount = amount;
            AbstractCard attackPreview = ((CardPowerTip) hover.makeTips(0).get(0)).card;
            AbstractCard blockPreview = ((CardPowerTip) hover.makeTips(1).get(0)).card;
            equal(8, attackPreview.damage, "mounted Neural Strike hover uses Strength");
            equal(7, blockPreview.block, "mounted Memory Guard hover uses Dexterity");
            hover.makeTips(-1);

            cards.get(0).calculateCardDamage(this.enemy);
            cards.get(0).use(this.player, this.enemy);
            AbstractGameAction hit = this.actions.remove(0);
            check(hit instanceof DamageAction, "mounted Neural Strike queues native damage");
            DamageInfo info = ReflectionHacks.getPrivate(hit, DamageAction.class, "info");
            equal(8, info.output, "mounted Neural Strike resolves without Focus");
            cards.get(1).calculateCardDamage(null);
            cards.get(1).use(this.player, null);
            AbstractGameAction gain = this.actions.remove(0);
            check(gain instanceof GainBlockAction && gain.amount == 7, "mounted Memory Guard resolves without Focus");
        }
    }

    private void checkOutsideCombat() {
        this.focus.amount = 3;
        ThreadEffectCard card = new ThreadEffectCard(Effect.GUARD, 3);
        card.applyPowers();
        equal(6, card.baseBlock, "Focus applies in combat");
        AbstractRoom room = AbstractDungeon.getCurrRoom();
        AbstractRoom.RoomPhase savedPhase = room.phase;
        MapRoomNode savedNode = AbstractDungeon.currMapNode;
        try {
            room.phase = AbstractRoom.RoomPhase.COMPLETE;
            card.applyPowers();
            equal(3, card.baseBlock, "Focus is zero outside combat");
            AbstractDungeon.player = null;
            card.calculateCardDamage(null);
            equal(3, card.block, "missing player displays the unmodified base");
            AbstractDungeon.player = this.player;
            AbstractDungeon.currMapNode = null;
            ThreadEffectCard area = new ThreadEffectCard(Effect.PULSE, 3);
            area.applyPowers();
            equal(3, area.damage, "without a room, an area preview uses the unmodified base");
        } finally {
            room.phase = savedPhase;
            AbstractDungeon.currMapNode = savedNode;
            AbstractDungeon.player = this.player;
        }
    }

    private void checkAreaDamage(int first, int second) {
        AbstractGameAction attack = this.actions.get(0);
        check(attack instanceof DamageAllEnemiesAction, "fixed attack queues native area damage");
        int[] hits = ReflectionHacks.getPrivate(attack, DamageAllEnemiesAction.class, "damage");
        check(Arrays.equals(new int[] {first, second}, hits), "unexpected fixed area damage " + Arrays.toString(hits));
    }

    private static void equal(int expected, int actual, String label) {
        check(expected == actual, label + ": expected " + expected + ", got " + actual);
    }

    private static void check(boolean condition, String label) {
        if (!condition) { throw new AssertionError(label); }
    }
}
