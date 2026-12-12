package Ptilopsis.powers;

import Ptilopsis.Ptilopsis;
import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.actions.common.LoseHPAction;
import com.megacrit.cardcrawl.core.AbstractCreature;
import com.megacrit.cardcrawl.core.CardCrawlGame;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.localization.PowerStrings;
import com.megacrit.cardcrawl.powers.AbstractPower;
import com.megacrit.cardcrawl.powers.FocusPower;
import com.megacrit.cardcrawl.rooms.AbstractRoom;

public class MasterTheoremPower extends AbstractPower {
    public static final String POWER_ID = Ptilopsis.makeID("MasterTheoremPower");

    private final AbstractCreature source;

    public MasterTheoremPower(AbstractCreature owner, AbstractCreature source, int amount) {
        this.ID = POWER_ID;
        this.name = getPowerStrings().NAME;
        this.owner = owner;
        this.source = source;
        this.type = PowerType.DEBUFF;
        this.isTurnBased = true;
        this.amount = amount;
        loadRegion("poison");
        updateDescription();
    }

    public static int applicationAmount(AbstractCreature source, int baseAmount) {
        if (source == null) { return Math.max(0, baseAmount); }
        AbstractPower focus = source.getPower(FocusPower.POWER_ID);
        AbstractPower constant = source.getPower(BigConstantPower.POWER_ID);
        long stacks = Math.max(0L, (long) baseAmount + (focus == null ? 0 : focus.amount));
        int doublings = constant == null ? 0 : Math.max(0, constant.amount);
        // Saturate before returning to the game's int stack counts.
        return (int) Math.min(Integer.MAX_VALUE, stacks << Math.min(31, doublings));
    }

    @Override
    public void stackPower(int stackAmount) {
        super.stackPower(Math.min(stackAmount, Integer.MAX_VALUE - this.amount));
    }

    @Override
    public void atStartOfTurn() {
        if (AbstractDungeon.getCurrRoom().phase != AbstractRoom.RoomPhase.COMBAT
                || AbstractDungeon.getMonsters().areMonstersBasicallyDead()
                || this.owner.isDeadOrEscaped()) {
            return;
        }

        flashWithoutSound();
        addToBot(new LoseHPAction(
                this.owner,
                this.source,
                this.amount,
                AbstractGameAction.AttackEffect.POISON
        ));
    }

    @Override
    public void atEndOfTurn(boolean isPlayer) {
        if (!isPlayer) {
            decay();
        }
    }

    public void decay() {
        if (this.owner.isPlayer || this.amount <= 1) {
            return;
        }

        if (ExtremeDataConstructionPower.isActive(this.source)) {
            updateDescription();
            return;
        }

        flashWithoutSound();
        this.amount -= this.amount / 2;
        updateDescription();
    }

    @Override
    public void updateDescription() {
        PowerStrings strings = getPowerStrings();
        this.description = strings.DESCRIPTIONS[0]
                + this.amount
                + strings.DESCRIPTIONS[decaySuppressed() ? 2 : 1];
    }

    private boolean decaySuppressed() {
        return ExtremeDataConstructionPower.isActive(this.source);
    }

    private static PowerStrings getPowerStrings() {
        return CardCrawlGame.languagePack.getPowerStrings(POWER_ID);
    }
}
