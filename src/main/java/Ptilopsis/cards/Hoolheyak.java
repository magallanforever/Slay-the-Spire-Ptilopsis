package Ptilopsis.cards;

import Ptilopsis.Ptilopsis;
import Ptilopsis.actions.ThreadCommandAction;
import com.megacrit.cardcrawl.actions.AbstractGameAction.AttackEffect;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.monsters.AbstractMonster;

public class Hoolheyak extends AbstractPtilopsisCard {
    public static final String ID = Ptilopsis.makeID(Hoolheyak.class.getSimpleName());

    public Hoolheyak() {
        super(ID, 2, CardType.ATTACK, CardRarity.RARE, CardTarget.ALL_ENEMY);
        this.isMultiDamage = true;
        this.damage = this.baseDamage = 12;
        this.magicNumber = this.baseMagicNumber = 1;
    }

    @Override
    public void use(AbstractPlayer player, AbstractMonster monster) {
        dealDamageToAll(player, AttackEffect.SLASH_HORIZONTAL);
        for (int i = 0; i < this.magicNumber; i++) {
            addToBot(new ThreadCommandAction(player, ThreadCommandAction.Command.TRIGGER_ALL_END_OF_TURN_EFFECTS));
        }
    }

    @Override
    public void upgrade() {
        if (!this.upgraded) {
            upgradeName();
            upgradeDamage(4);
            upgradeMagicNumber(1);
        }
    }
}
