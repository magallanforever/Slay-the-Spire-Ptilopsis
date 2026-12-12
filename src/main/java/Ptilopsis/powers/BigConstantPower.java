package Ptilopsis.powers;

import Ptilopsis.Ptilopsis;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.core.CardCrawlGame;
import com.megacrit.cardcrawl.powers.AbstractPower;

public class BigConstantPower extends AbstractPower {
    public static final String POWER_ID = Ptilopsis.makeID("BigConstantPower");

    public BigConstantPower(AbstractPlayer player) {
        this.ID = POWER_ID;
        this.name = CardCrawlGame.languagePack.getPowerStrings(POWER_ID).NAME;
        this.owner = player;
        this.amount = 1;
        this.type = PowerType.BUFF;
        loadRegion("focus");
        updateDescription();
    }

    @Override
    public void updateDescription() {
        this.description = CardCrawlGame.languagePack.getPowerStrings(POWER_ID).DESCRIPTIONS[0];
    }
}
