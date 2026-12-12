package Ptilopsis.powers;

import Ptilopsis.Ptilopsis;
import Ptilopsis.actions.ThreadCommandAction;
import Ptilopsis.threads.effects.MeeboThreadEffect;
import Ptilopsis.ui.ThreadUiText;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.core.CardCrawlGame;
import com.megacrit.cardcrawl.localization.PowerStrings;
import com.megacrit.cardcrawl.powers.AbstractPower;

public class MayerPower extends AbstractPower {
    public static final String POWER_ID = Ptilopsis.makeID("MayerPower");

    public MayerPower(AbstractPlayer player, int amount) {
        this.ID = POWER_ID;
        this.name = CardCrawlGame.languagePack.getPowerStrings(POWER_ID).NAME;
        this.owner = player;
        this.amount = amount;
        this.type = PowerType.BUFF;
        loadRegion("loop");
        updateDescription();
    }

    @Override
    public void atStartOfTurn() {
        AbstractPlayer player = (AbstractPlayer) this.owner;
        if (player.maxOrbs == 0) {
            return;
        }
        flash();
        for (int i = 0; i < this.amount; i++) {
            addToBot(new ThreadCommandAction(player, ThreadCommandAction.Command.INSTALL_READ_ONLY, new MeeboThreadEffect()));
        }
    }

    @Override
    public void stackPower(int stackAmount) {
        super.stackPower(stackAmount);
        updateDescription();
    }

    @Override
    public void updateDescription() {
        PowerStrings strings = CardCrawlGame.languagePack.getPowerStrings(POWER_ID);
        this.description = ThreadUiText.plainKeywords(strings.DESCRIPTIONS[0] + this.amount + strings.DESCRIPTIONS[1]);
    }
}
