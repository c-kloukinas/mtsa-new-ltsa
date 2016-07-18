package MTSA2RATSY.model.formula;

public class BinaryNode extends FormulaNode {
	protected Operator 		operator;
	protected FormulaNode	leftNode;
	protected FormulaNode	rightNode;
	
	public Operator getOperator(){
		return operator;
	}
	
	public FormulaNode getLeftNode(){
		return leftNode;
	}	
	
	public FormulaNode getRighttNode(){
		return rightNode;
	}	
	
	public BinaryNode(Operator operator, FormulaNode leftNode, FormulaNode rightNode){
		this.operator	= operator;
		this.leftNode	= leftNode;
		this.rightNode	= rightNode;
	}
	
	@Override
	public String getDescription() {
		return "(" + leftNode.getDescription() + operator.getDescription() + rightNode.getDescription() + ")";
	}

	@Override
	public String getXMLDescription() {
		// TODO Auto-generated method stub
		return "<node>" + getDescription() + "</node>";
	}

}