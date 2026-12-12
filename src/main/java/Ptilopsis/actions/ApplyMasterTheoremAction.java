package Ptilopsis.actions;

import Ptilopsis.powers.MasterTheoremPower;
import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.actions.common.ApplyPowerAction;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.monsters.AbstractMonster;

/** Compute newly applied stacks when the action resolves, then use native debuff application. */
public final class ApplyMasterTheoremAction extends AbstractGameAction {
    public ApplyMasterTheoremAction(AbstractPlayer player, AbstractMonster enemy, int baseAmount) {
        this.source = player;
        this.target = enemy;
        this.amount = baseAmount;
        this.actionType = ActionType.DEBUFF;
    }

    @Override
    public void update() {
        if (this.isDone) { return; }
        this.isDone = true;
        if (this.target == null || this.target.isDeadOrEscaped()) { return; }
        int stacks = MasterTheoremPower.applicationAmount(this.source, this.amount);
        if (stacks > 0) {
            addToTop(new ApplyPowerAction(this.target, this.source,
                    new MasterTheoremPower(this.target, this.source, stacks), stacks));
        }
    }
}
