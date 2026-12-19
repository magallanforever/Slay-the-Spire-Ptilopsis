package Ptilopsis.cards;

import Ptilopsis.Ptilopsis;
import Ptilopsis.actions.ThreadCommandAction;
import com.megacrit.cardcrawl.actions.AbstractGameAction;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.monsters.AbstractMonster;

public class HardwareInterrupt extends AbstractPtilopsisCard {
    public static final String ID = Ptilopsis.makeID(HardwareInterrupt.class.getSimpleName());

    public HardwareInterrupt() {
        super(ID, 1, CardType.ATTACK, CardRarity.COMMON, CardTarget.ENEMY);
        this.damage = this.baseDamage = 3;
    }

    @Override
    public void use(AbstractPlayer player, AbstractMonster monster) {
        dealDamage(player, monster, AbstractGameAction.AttackEffect.SLASH_DIAGONAL);
        addToBot(new ThreadCommandAction(player, ThreadCommandAction.Command.TRIGGER_LEFTMOST_DESTRUCT_EFFECT));
    }

    @Override
    public void upgrade() {
        if (!this.upgraded) {
            upgradeName();
            upgradeDamage(2);
        }
    }
}
