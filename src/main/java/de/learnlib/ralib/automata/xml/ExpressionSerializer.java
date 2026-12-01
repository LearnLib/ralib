package de.learnlib.ralib.automata.xml;

import gov.nasa.jpf.constraints.api.Expression;
import gov.nasa.jpf.constraints.api.Variable;
import gov.nasa.jpf.constraints.expressions.AbstractExpressionVisitor;
import gov.nasa.jpf.constraints.expressions.Constant;
import gov.nasa.jpf.constraints.expressions.Negation;
import gov.nasa.jpf.constraints.expressions.NumericBooleanExpression;
import gov.nasa.jpf.constraints.expressions.PropositionalCompound;

public class ExpressionSerializer {

	public static String serialize(Expression<Boolean> expression) {
		ExpressionSerializerVisitor visitor = new ExpressionSerializerVisitor();
		StringBuilder sb = new StringBuilder();
		expression.accept(visitor, sb);
		return sb.toString();
	}

	private static class ExpressionSerializerVisitor extends AbstractExpressionVisitor<Void, StringBuilder> {
		  public <E> Void visit(Constant<E> c, StringBuilder data) {
			  data.append(c.toString());
			  return null;
		  }

		  public <E> Void visit(Variable<E> v, StringBuilder data) {
			  data.append(v.getName());
			  return null;
		  }

		  public Void visit(NumericBooleanExpression n, StringBuilder data) {
			  n.getLeft().accept(this, data);
			  data.append(" ").append(n.getComparator()).append(" ");
			  n.getRight().accept(this,  data);
			  return null;
		  }

		  public Void visit(Negation n, StringBuilder data) {
			  if (n.getNegated() instanceof NumericBooleanExpression) {

			  } else {
				  throw new UnsupportedOperationException("Currently");
			  }
			  data.append("!").append("(");
			  n.getNegated().accept(this, data);
			  data.append(")");
		 	  return null;
		  }

		  public Void visit(PropositionalCompound n, StringBuilder data) {
			  data.append("!").append("(");
			  n.getLeft().accept(this, data);
			  data.append(" ").append(n.getOperator()).append(" ");
			  n.getRight().accept(this,  data);
			  data.append(")");
			  return null;
		  }

	}


}
