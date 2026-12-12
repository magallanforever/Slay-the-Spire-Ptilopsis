package Ptilopsis.powers;

import Ptilopsis.Ptilopsis;
import Ptilopsis.ui.ThreadUiText;
import com.megacrit.cardcrawl.actions.common.GainBlockAction;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.core.CardCrawlGame;
import com.megacrit.cardcrawl.localization.PowerStrings;
import com.megacrit.cardcrawl.powers.AbstractPower;

public class ClockSyncPower extends AbstractPower {
    public static final String POWER_ID = Ptilopsis.makeID("ClockSyncPower");

    public ClockSyncPower(AbstractPlayer player, int amount) {
        this.ID = POWER_ID;
        this.name = CardCrawlGame.languagePack.getPowerStrings(POWER_ID).NAME;
        this.owner = player;
        this.amount = amount;
        this.type = PowerType.BUFF;
        loadRegion("focus");
        updateDescription();
    }

    public void onFixedThreadConstructed() {
        flash();
        // GainBlockAction accepts the final amount and applies Calcification through addBlock.
        float block = this.amount;
        for (AbstractPower power : this.owner.powers) {
            block = power.modifyBlock(block);
        }
        for (AbstractPower power : this.owner.powers) {
            block = power.modifyBlockLast(block);
        }
        addToBot(new GainBlockAction(this.owner, this.owner, Math.max(0, (int) block)));
    }

    @Override
    public void updateDescription() {
        PowerStrings strings = CardCrawlGame.languagePack.getPowerStrings(POWER_ID);
        this.description = ThreadUiText.plainKeywords(strings.DESCRIPTIONS[0] + this.amount + strings.DESCRIPTIONS[1]);
    }
}
