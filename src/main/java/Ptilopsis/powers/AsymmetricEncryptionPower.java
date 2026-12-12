package Ptilopsis.powers;

import Ptilopsis.Ptilopsis;
import Ptilopsis.threads.ThreadOrb;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.core.AbstractCreature;
import com.megacrit.cardcrawl.core.CardCrawlGame;
import com.megacrit.cardcrawl.orbs.AbstractOrb;
import com.megacrit.cardcrawl.powers.AbstractPower;

/** Combat-owned upgrade policy; independent of the shared growth counters. */
public class AsymmetricEncryptionPower extends AbstractPower {
    public static final String POWER_ID = Ptilopsis.makeID("AsymmetricEncryptionPower");

    public AsymmetricEncryptionPower(AbstractPlayer player) {
        this.ID = POWER_ID;
        this.name = CardCrawlGame.languagePack.getPowerStrings(POWER_ID).NAME;
        this.owner = player;
        this.type = PowerType.BUFF;
        this.amount = -1;
        loadRegion("focus");
        updateDescription();
    }

    public static boolean isActive(AbstractCreature creature) {
        return creature != null && creature.hasPower(POWER_ID);
    }

    @Override
    public void onInitialApplication() {
        for (AbstractOrb orb : ((AbstractPlayer) this.owner).orbs) {
            if (orb instanceof ThreadOrb) { orb.updateDescription(); }
        }
    }

    @Override
    public void stackPower(int stackAmount) {
        this.fontScale = 8.0F;
        // Upgrading twice does not add another bonus or change accumulated growth.
    }

    @Override
    public void updateDescription() {
        this.description = CardCrawlGame.languagePack.getPowerStrings(POWER_ID).DESCRIPTIONS[0];
    }
}
