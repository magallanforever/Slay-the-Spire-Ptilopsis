package Ptilopsis.powers;

import Ptilopsis.Ptilopsis;
import Ptilopsis.threads.ThreadNetwork;
import com.megacrit.cardcrawl.actions.common.RemoveSpecificPowerAction;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.core.CardCrawlGame;
import com.megacrit.cardcrawl.localization.PowerStrings;
import com.megacrit.cardcrawl.powers.AbstractPower;

public class HoolheyakPower extends AbstractPower {
    public static final String POWER_ID = Ptilopsis.makeID("HoolheyakPower");

    private boolean removing;

    public HoolheyakPower(AbstractPlayer owner, int amount) {
        this.ID = POWER_ID;
        this.name = getPowerStrings().NAME;
        this.owner = owner;
        this.amount = amount;
        this.type = PowerType.BUFF;
        this.isTurnBased = true;
        loadRegion("loop");
        updateDescription();
    }

    @Override
    public void stackPower(int stackAmount) {
        super.stackPower(stackAmount);
        updateDescription();
    }

    @Override
    public void atEndOfTurnPreEndTurnCards(boolean isPlayer) {
        if (!isPlayer || this.removing || !(this.owner instanceof AbstractPlayer)) {
            return;
        }
        this.removing = true;
        flash();
        ThreadNetwork threadNetwork = ThreadNetwork.forPlayer((AbstractPlayer) this.owner);
        for (int i = 0; i < this.amount; i++) {
            threadNetwork.triggerAllEndOfTurnEffects();
        }
        addToBot(new RemoveSpecificPowerAction(this.owner, this.owner, this));
    }

    @Override
    public void atEndOfTurn(boolean isPlayer) {
        if (!isPlayer || this.removing) {
            return;
        }
        // Clear cleanly if replayed during turn end after PreEndTurnCards already ran.
        this.removing = true;
        addToBot(new RemoveSpecificPowerAction(this.owner, this.owner, this));
    }

    @Override
    public void updateDescription() {
        PowerStrings strings = getPowerStrings();
        this.description = strings.DESCRIPTIONS[0] + this.amount + strings.DESCRIPTIONS[1];
    }

    private static PowerStrings getPowerStrings() {
        return CardCrawlGame.languagePack.getPowerStrings(POWER_ID);
    }
}
