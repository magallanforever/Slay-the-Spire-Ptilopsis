package Ptilopsis.powers;

import Ptilopsis.Ptilopsis;
import Ptilopsis.actions.GenerateRandomFormCardsAction;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.core.CardCrawlGame;
import com.megacrit.cardcrawl.powers.AbstractPower;

public class RandomFormPower extends AbstractPower {
    public static final String POWER_ID = Ptilopsis.makeID("RandomFormPower");
    private static final int TURN_DRAW = 10;

    public RandomFormPower(AbstractPlayer player, int cardsPerType) {
        this.ID = POWER_ID;
        this.name = CardCrawlGame.languagePack.getPowerStrings(POWER_ID).NAME;
        this.owner = player;
        this.amount = cardsPerType;
        this.type = PowerType.BUFF;
        loadRegion("draw");
        updateDescription();
    }

    public static int turnDraw(AbstractPlayer player, int normalDraw) {
        return player.hasPower(POWER_ID) ? TURN_DRAW : normalDraw;
    }

    @Override
    public void atEndOfTurn(boolean isPlayer) {
        if (isPlayer && this.amount > 0 && !this.owner.isDeadOrEscaped()) {
            flash();
            addToBot(new GenerateRandomFormCardsAction((AbstractPlayer) this.owner, this.amount));
        }
    }

    @Override
    public void updateDescription() {
        String[] text = CardCrawlGame.languagePack.getPowerStrings(POWER_ID).DESCRIPTIONS;
        this.description = text[0] + this.amount + text[1];
    }
}
