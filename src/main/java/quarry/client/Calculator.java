package quarry.client;
import java.math.*;

final class Calculator {
   private final String s;
   private int i;
   private static final MathContext M=MathContext.DECIMAL64;
   private Calculator(String s){this.s=s;}
   static String compute(String raw){
      try{
         if(raw.length()>160)throw new IllegalArgumentException();
         Calculator c=new Calculator(raw.replace(" ","").replace(',','.').replace('×','*').replace('÷','/'));
         BigDecimal n=c.sum();
         if(c.i!=c.s.length())throw new IllegalArgumentException();
         return n.stripTrailingZeros().toPlainString();
      }catch(RuntimeException e){return "Проверь выражение и деление на ноль";}
   }
   private boolean eat(char ch){if(i<s.length() && s.charAt(i)==ch){i++;return true;}return false;}
   private BigDecimal sum(){
      BigDecimal n=term();
      while(true)if(eat('+'))n=n.add(term(),M);else if(eat('-'))n=n.subtract(term(),M);else return n;
   }
   private BigDecimal term(){
      BigDecimal n=atom();
      while(true)if(eat('*'))n=n.multiply(atom(),M);else if(eat('/'))n=n.divide(atom(),M);else return n;
   }
   private BigDecimal atom(){
      if(eat('-'))return atom().negate();
      if(eat('+'))return atom();
      if(eat('(')){BigDecimal n=sum();if(!eat(')'))throw new IllegalArgumentException();return n;}
      int from=i;
      while(i<s.length() && "0123456789.".indexOf(s.charAt(i))>=0)i++;
      return new BigDecimal(s.substring(from,i),M);
   }
}
