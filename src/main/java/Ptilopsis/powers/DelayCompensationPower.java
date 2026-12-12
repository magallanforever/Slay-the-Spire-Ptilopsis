package Ptilopsis.powers;

import Ptilopsis.Ptilopsis;
import com.megacrit.cardcrawl.actions.common.RemoveSpecificPowerAction;
import com.megacrit.cardcrawl.actions.utility.DrawPileToHandAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.core.CardCrawlGame;
import com.megacrit.cardcrawl.powers.AbstractPower;

public class DelayCompensationPower extends AbstractPower {
    public static final String POWER_ID = Ptilopsis.makeID("DelayCompensationPower");

    public DelayCompensationPower(AbstractPlayer player, int turns) {
        this.ID = POWER_ID;
        this.name = CardCrawlGame.languagePack.getPowerStrings(POWER_ID).NAME;
        this.owner = player;
        this.amount = turns;
        this.type = PowerType.BUFF;
        this.isTurnBased = true;
        loadRegion("draw");
        updateDescription();
    }

    @Override
    public void atStartOfTurn() {
        if (this.owner.hasPower(RandomFormPower.POWER_ID)) {
            drawPower();
        }
    }

    @Override
    public void atStartOfTurnPostDraw() {
        if (!this.owner.hasPower(RandomFormPower.POWER_ID)) {
            drawPower();
        }
    }

    private void drawPower() {
        if (this.amount <= 0 || this.owner.isDeadOrEscaped()) { return; }
        flash();
        addToBot(new DrawPileToHandAction(1, AbstractCard.CardType.POWER));
        this.amount--;
        updateDescription();
        if (this.amount == 0) {
            addToBot(new RemoveSpecificPowerAction(this.owner, this.owner, this));
        }
    }

    @Override
    public void stackPower(int stackAmount) {
        super.stackPower(stackAmount);
        updateDescription();
    }

    @Override
    public void updateDescription() {
        String[] text = CardCrawlGame.languagePack.getPowerStrings(POWER_ID).DESCRIPTIONS;
        this.description = text[0] + this.amount + text[1];
    }
}
