package Ptilopsis.powers;

import Ptilopsis.Ptilopsis;
import Ptilopsis.cards.CardCostOrder;
import Ptilopsis.cards.DrawPileOrder;
import com.megacrit.cardcrawl.actions.common.ApplyPowerAction;
import com.megacrit.cardcrawl.actions.common.GainBlockAction;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.core.CardCrawlGame;
import com.megacrit.cardcrawl.powers.AbstractPower;
import com.megacrit.cardcrawl.powers.EnergizedBluePower;

public class SortedCachePower extends AbstractPower {
    public static final String POWER_ID = Ptilopsis.makeID("SortedCachePower");
    private int energy = 1;

    public SortedCachePower(AbstractPlayer player, int block) {
        this.ID = POWER_ID;
        this.name = CardCrawlGame.languagePack.getPowerStrings(POWER_ID).NAME;
        this.owner = player;
        this.amount = block;
        this.type = PowerType.BUFF;
        loadRegion("armor");
        updateDescription();
    }

    @Override
    public void stackPower(int stackAmount) {
        super.stackPower(stackAmount);
        // Each application supplies 1 Energy, regardless of the card's upgrade.
        this.energy++;
        updateDescription();
    }

    @Override
    public void atEndOfTurnPreEndTurnCards(boolean isPlayer) {
        if (!isPlayer) { return; }
        AbstractPlayer player = (AbstractPlayer) this.owner;
        if (player.drawPile.isEmpty()
                || !DrawPileOrder.isSortedAscending(player.drawPile.group, CardCostOrder::effectiveCost)) { return; }
        flash();
        addToBot(new GainBlockAction(player, player, this.amount));
        addToBot(new ApplyPowerAction(player, player, new EnergizedBluePower(player, this.energy), this.energy));
    }

    @Override
    public void updateDescription() {
        String[] parts = CardCrawlGame.languagePack.getPowerStrings(POWER_ID).DESCRIPTIONS;
        this.description = parts[0] + this.amount + parts[1] + this.energy + parts[2];
    }
}
