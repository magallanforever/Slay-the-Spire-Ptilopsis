package Ptilopsis.threads;

import Ptilopsis.cards.CoroutineYield;
import Ptilopsis.cards.CrystallineDream;
import Ptilopsis.cards.Ifrit;
import Ptilopsis.cards.Mayer;
import Ptilopsis.cards.ProtocolConcurrency;
import Ptilopsis.powers.ClockSyncPower;
import Ptilopsis.powers.HyperthreadingPower;
import Ptilopsis.powers.MayerPower;
import Ptilopsis.threads.effects.CardThreadFunction;
import Ptilopsis.threads.effects.ScorchedEarthThreadEffect;
import Ptilopsis.ui.ThreadPreview;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.evacipated.cardcrawl.modthespire.lib.SpireField;
import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.actions.GameActionManager;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.cards.CardGroup;
import com.megacrit.cardcrawl.cards.DamageInfo;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.core.AbstractCreature;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.helpers.Hitbox;
import com.megacrit.cardcrawl.helpers.ImageMaster;
import com.megacrit.cardcrawl.helpers.PowerTip;
import com.megacrit.cardcrawl.monsters.AbstractMonster;
import com.megacrit.cardcrawl.monsters.MonsterGroup;
import com.megacrit.cardcrawl.monsters.exordium.JawWorm;
import com.megacrit.cardcrawl.orbs.AbstractOrb;
import com.megacrit.cardcrawl.orbs.EmptyOrbSlot;
import com.megacrit.cardcrawl.powers.AbstractPower;
import com.megacrit.cardcrawl.powers.VulnerablePower;
import com.megacrit.cardcrawl.powers.WeakPower;
import com.megacrit.cardcrawl.stances.NeutralStance;
import com.megacrit.cardcrawl.vfx.TintEffect;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class RhineLabGoldCardTest {
    static void run() throws Exception {
        for (String icon : new String[] {"weak", "vulnerable"}) {
            TextureRegion region = new TextureRegion(ImageMaster.WHITE_SQUARE_IMG);
            AbstractPower.atlas.addRegion("48/" + icon, region);
            AbstractPower.atlas.addRegion("128/" + icon, region);
        }
        AbstractPlayer savedPlayer = AbstractDungeon.player;
        GameActionManager savedActions = AbstractDungeon.actionManager;
        MonsterGroup savedMonsters = AbstractDungeon.getCurrRoom().monsters;
        SpireField<Set<ThreadCardPlayback>> original = ThreadCardPlayback.Origin.ancestors;
        // ModTheSpire does not inject per-card fields in the offline runner.
        ThreadCardPlayback.Origin.ancestors = new SpireField<Set<ThreadCardPlayback>>(HashSet::new) {
            private final Map<Object, Set<ThreadCardPlayback>> values = new IdentityHashMap<>();

            @Override public Set<ThreadCardPlayback> get(Object card) { return this.values.get(card); }
            @Override public void set(Object card, Set<ThreadCardPlayback> value) { this.values.put(card, value); }
        };
        ProbePlayer player = ThreadCombatTest.bare(ProbePlayer.class);
        player.isPlayer = true;
        player.currentHealth = player.maxHealth = 100;
        player.hb = new Hitbox(10, 10);
        player.powers = new ArrayList<>();
        player.relics = new ArrayList<>();
        player.orbs = new ArrayList<>();
        player.hand = new CardGroup(CardGroup.CardGroupType.HAND);
        player.stance = new NeutralStance();
        AbstractDungeon.player = player;
        try {
            check(!player.getStartingDeck().contains(Ifrit.ID) && !player.getStartingDeck().contains(Mayer.ID),
                    "new rares are absent from the starting deck");
            testIfrit(player, false);
            testIfrit(player, true);
            testMountedIfrit(player);
            testMayer(player);
            testMayerWithoutSlots(player);
        } finally {
            ThreadCardPlayback.Origin.ancestors = original;
            AbstractDungeon.getCurrRoom().monsters = savedMonsters;
            AbstractDungeon.actionManager = savedActions;
            AbstractDungeon.player = savedPlayer;
        }
        System.out.println("rhine_lab_gold_cards_ok");
    }

    private static void testIfrit(AbstractPlayer player, boolean upgraded) throws Exception {
        ProbeEnemy first = enemy(300);
        ProbeEnemy second = enemy(300);
        ProbeEnemy defeated = enemy(1);
        defeated.revives = true;
        reset(player, 1, first, second, defeated);
        player.powers.add(new ClockSyncPower(player, 3));
        Ifrit card = new Ifrit();
        if (upgraded) {
            card.upgrade();
            card.upgrade();
        }
        int hit = upgraded ? 16 : 12;
        int functionDamage = upgraded ? 9 : 6;
        int destructDamage = upgraded ? 18 : 12;
        check(card.type == AbstractCard.CardType.ATTACK && card.rarity == AbstractCard.CardRarity.RARE
                && card.target == AbstractCard.CardTarget.ALL_ENEMY
                && card.cost == 2 && !card.exhaust && card.baseDamage == hit, "Ifrit card settings");
        play(player, card);
        assertEnemies(first, second, 300 - hit, VulnerablePower.POWER_ID, 2);
        check(defeated.halfDead && stacks(defeated, VulnerablePower.POWER_ID) == 0,
                "a monster reduced to half-dead by this hit receives no Vulnerable");
        ThreadOrb orb = (ThreadOrb) player.orbs.get(0);
        check(!orb.isMutable() && orb.name.equals(upgraded ? "Scorched Earth+" : "Scorched Earth"),
                "Ifrit installs the corresponding fixed thread");
        check(player.currentBlock == 3, "Scorched Earth construction triggers Clock Sync once");

        clearPowers(first, second);
        ScorchedEarthThreadEffect effect = new ScorchedEarthThreadEffect(upgraded);
        PowerTip tip = new ThreadPreview(effect, false).makeTips(0).get(0);
        check(tip.header.equals(orb.name) && tip.body.contains("Construct: None") &&
                tip.body.contains("Function: At turn end: Deal #y" + functionDamage)
                && tip.body.contains("Destruct: Deal #y" + destructDamage) && tip.body.contains("2 Vulnerable"),
                "Scorched Earth hover shows the matching function and destruction");
        effect.makePreviewCards().get(0).baseDamage = 999;
        effect.makeDestructPreviewCards().get(0).baseDamage = 999;
        check(AbstractDungeon.actionManager.actions.isEmpty() && AbstractDungeon.actionManager.cardQueue.isEmpty(),
                "preview does not play any card");
        effect.atEndOfTurn(player);
        assertToken("Ptilopsis:ScorchedEarth", functionDamage);
        drain(player);
        int health = 300 - hit - functionDamage;
        assertEnemies(first, second, health, VulnerablePower.POWER_ID, 0);

        orb.onEndOfTurn();
        assertToken("Ptilopsis:ScorchedEarth", functionDamage);
        drain(player);
        play(player, new ProtocolConcurrency());
        health -= 2 * functionDamage;
        assertEnemies(first, second, health, VulnerablePower.POWER_ID, 0);
        play(player, new CoroutineYield());
        health -= destructDamage;
        assertEnemies(first, second, health, VulnerablePower.POWER_ID, 2);
        check(player.orbs.get(0) == orb, "Pulse Secretion keeps Scorched Earth in its slot");

        clearPowers(first, second);
        new HyperthreadingPower(player, 1, true).atEndOfTurnPreEndTurnCards(true);
        drain(player);
        health -= destructDamage + destructDamage * 3 / 2;
        assertEnemies(first, second, health, VulnerablePower.POWER_ID, 4);
        check(player.orbs.get(0) == orb, "Hyperthreading+ triggers both edges without removing the thread");

        clearPowers(first, second);
        ThreadNetwork.forPlayer(player).destructLeftmost();
        assertToken("Ptilopsis:ScorchedEarthRelease", destructDamage);
        drain(player);
        assertEnemies(first, second, health - destructDamage, VulnerablePower.POWER_ID, 2);
        check(player.orbs.get(0) instanceof EmptyOrbSlot, "actual destruction vacates the slot");
    }

    private static void testMountedIfrit(AbstractPlayer player) throws Exception {
        ProbeEnemy first = enemy(100);
        ProbeEnemy second = enemy(100);
        reset(player, 2, first, second);
        Ifrit card = new Ifrit();
        card.upgrade();
        ThreadNetwork.forPlayer(player).mountMutable(new CardThreadFunction(card));
        ThreadOrb mounted = (ThreadOrb) player.orbs.get(0);
        mounted.onEndOfTurn();
        drain(player);
        assertEnemies(first, second, 84, VulnerablePower.POWER_ID, 2);
        check(player.orbs.get(0) == mounted && !mounted.isEmpty() && !((ThreadOrb) player.orbs.get(1)).isMutable(),
                "mounted Ifrit replays and constructs a fixed thread without expiring");
        mounted.onEndOfTurn();
        drain(player);
        assertEnemies(first, second, 60, VulnerablePower.POWER_ID, 4);
    }

    private static void testMayer(AbstractPlayer player) throws Exception {
        ProbeEnemy first = enemy(400);
        ProbeEnemy second = enemy(400);
        reset(player, 4, first, second);
        player.powers.add(new ClockSyncPower(player, 3));
        ThreadNetwork network = ThreadNetwork.forPlayer(player);
        network.installNewMutable(new CardThreadFunction(new ProtocolConcurrency()));
        AbstractOrb oldMounted = player.orbs.get(0);
        Mayer card = new Mayer();
        check(card.type == AbstractCard.CardType.POWER && card.rarity == AbstractCard.CardRarity.RARE
                && card.target == AbstractCard.CardTarget.SELF && card.cost == 2, "Mayer card settings");
        card.use(player, null);
        check(ThreadNetwork.threadCount(player) == 1 && stacks(player, MayerPower.POWER_ID) == 0,
                "Mayer queues construction and power application");
        network.createEmptyMutableSlot();
        AbstractOrb oldEmpty = player.orbs.get(1);
        drain(player);
        check(player.orbs.get(0) == oldMounted && player.orbs.get(1) == oldEmpty && ThreadNetwork.threadCount(player) == 4,
                "Mayer counts native empty slots at resolution and preserves both kinds of Mutable Thread");
        ThreadOrb firstMeebo = (ThreadOrb) player.orbs.get(2);
        ThreadOrb secondMeebo = (ThreadOrb) player.orbs.get(3);
        check(!firstMeebo.isMutable() && !secondMeebo.isMutable() && firstMeebo.name.equals("Meebo")
                && secondMeebo.name.equals("Meebo") && player.currentBlock == 6,
                "each Meebo is fixed and grants Clock Sync Block once");
        MayerPower power = (MayerPower) player.getPower(MayerPower.POWER_ID);
        check(power.type == AbstractPower.PowerType.BUFF && power.amount == 1, "Mayer grants one stack");

        card.upgrade();
        card.upgrade();
        check(card.cost == 1 && card.timesUpgraded == 1, "Mayer upgrade only reduces cost");
        play(player, card);
        check(player.orbs.get(0) == oldMounted && player.orbs.get(1) == oldEmpty && player.orbs.get(2) == firstMeebo
                && player.orbs.get(3) == secondMeebo && player.currentBlock == 6 && power.amount == 2
                && power.description.contains("#y2 Meebo"), "full-slot play only stacks the Power");

        power.atStartOfTurn();
        drain(player);
        check(player.orbs.get(0) == firstMeebo && player.orbs.get(1) == secondMeebo && player.currentBlock == 12,
                "two stacks evict the two oldest threads in order and trigger Clock Sync for each replacement");
        assertEnemies(first, second, 400, WeakPower.POWER_ID, 0);
        AbstractOrb thirdMeebo = player.orbs.get(2);
        AbstractOrb fourthMeebo = player.orbs.get(3);
        power.atStartOfTurn();
        drain(player);
        check(player.orbs.get(0) == thirdMeebo && player.orbs.get(1) == fourthMeebo && player.currentBlock == 18,
                "the next two insertions evict exactly the oldest Meebos");
        assertEnemies(first, second, 372, WeakPower.POWER_ID, 2);

        List<AbstractOrb> meebos = new ArrayList<>(player.orbs);
        for (AbstractOrb orb : meebos) {
            orb.onEndOfTurn();
        }
        assertToken("Ptilopsis:CacheBarrier", 0);
        drain(player);
        check(player.currentBlock == 34, "all four Meebos grant exactly 4 Block each at turn end");
        play(player, new CoroutineYield());
        assertEnemies(first, second, 316, WeakPower.POWER_ID, 6);
        check(player.orbs.equals(meebos), "Pulse Secretion triggers every Meebo without removing any");
        play(player, new CrystallineDream());
        assertEnemies(first, second, 260, WeakPower.POWER_ID, 10);
        check(ThreadNetwork.threadCount(player) == 0 && player.currentBlock == 58,
                "Crystalline Dream removes all four Meebos and gains 6 Block per thread");

        power.atStartOfTurn();
        drain(player);
        check(ThreadNetwork.threadCount(player) == 2 && player.currentBlock == 64,
                "Mayer refills empty slots at the next turn start, one per stack");
        assertEnemies(first, second, 260, WeakPower.POWER_ID, 10);
    }

    private static void testMayerWithoutSlots(AbstractPlayer player) throws Exception {
        reset(player, 0, enemy(100));
        player.powers.add(new ClockSyncPower(player, 3));
        play(player, new Mayer());
        AbstractPower power = player.getPower(MayerPower.POWER_ID);
        check(power != null && power.amount == 1, "zero slots still allow MayerPower");
        power.atStartOfTurn();
        drain(player);
        check(player.orbs.isEmpty() && player.currentBlock == 0, "zero slots cannot construct a Meebo");
    }

    private static void assertToken(String id, int damage) {
        AbstractCard card = AbstractDungeon.actionManager.cardQueue.get(0).card;
        check(card.cardID.equals(id) && card.baseDamage == damage && card.rarity == AbstractCard.CardRarity.SPECIAL
                && card.freeToPlayOnce && card.purgeOnUse, "temporary effect uses the expected SPECIAL card");
    }

    private static void play(AbstractPlayer player, AbstractCard card) {
        card.calculateCardDamage(null);
        card.use(player, null);
        drain(player);
    }

    private static void drain(AbstractPlayer player) {
        GameActionManager manager = AbstractDungeon.actionManager;
        int budget = 600;
        while (!manager.actions.isEmpty() || !manager.cardQueue.isEmpty()) {
            check(budget-- > 0, "combat queue terminates");
            if (manager.actions.isEmpty()) {
                AbstractCard card = manager.cardQueue.remove(0).card;
                player.cardInUse = card;
                card.calculateCardDamage(null);
                card.use(player, null);
            } else {
                AbstractGameAction action = manager.actions.remove(0);
                while (!action.isDone) {
                    check(budget-- > 0, "native action terminates");
                    action.update();
                }
                if (manager.actions.isEmpty()) {
                    player.cardInUse = null;
                }
            }
        }
        player.cardInUse = null;
    }

    private static void reset(AbstractPlayer player, int slots, AbstractMonster... enemies) {
        AbstractDungeon.actionManager = new GameActionManager();
        AbstractDungeon.getCurrRoom().monsters = new MonsterGroup(enemies);
        player.powers.clear();
        player.orbs.clear();
        player.maxOrbs = slots;
        player.currentBlock = 0;
        for (int i = 0; i < slots; i++) {
            player.orbs.add(new EmptyOrbSlot());
        }
    }

    private static void clearPowers(AbstractMonster first, AbstractMonster second) {
        first.powers.clear();
        second.powers.clear();
    }

    private static void assertEnemies(AbstractMonster first, AbstractMonster second, int health, String id, int amount) {
        check(first.currentHealth == health && second.currentHealth == health,
                "both enemies should have " + health + " HP, got " + first.currentHealth + " and " + second.currentHealth);
        check(stacks(first, id) == amount && stacks(second, id) == amount, "both enemies should have " + amount + " " + id);
    }

    private static int stacks(AbstractCreature owner, String id) {
        AbstractPower power = owner.getPower(id);
        return power == null ? 0 : power.amount;
    }

    private static ProbeEnemy enemy(int health) throws Exception {
        ProbeEnemy enemy = ThreadCombatTest.bare(ProbeEnemy.class);
        enemy.currentHealth = enemy.maxHealth = health;
        enemy.powers = new ArrayList<>();
        enemy.hb = new Hitbox(10, 10);
        enemy.tint = new TintEffect();
        return enemy;
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static final class ProbePlayer extends ThreadCombatTest.ProbeOrbPlayer {
        @Override public void addBlock(int amount) { this.currentBlock += amount; }
    }

    private static final class ProbeEnemy extends JawWorm {
        boolean revives;

        private ProbeEnemy() { super(0, 0); }
        @Override public void applyPowers() { }
        @Override public void damage(DamageInfo info) {
            this.currentHealth = Math.max(0, this.currentHealth - info.output);
            this.isDying = this.currentHealth == 0 && !this.revives;
            this.halfDead = this.currentHealth == 0 && this.revives;
        }
    }
}
