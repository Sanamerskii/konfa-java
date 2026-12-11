grammar Config;

program : statement* EOF ;
statement : value (ARROW identifier)? ;

value
    : BINARY        # binaryValue
    | STRING        # stringValue
    | array         # arrayValue
    | interpolation # computedValue
    ;

array : LBRACKET (value (SEMICOLON value)*)? RBRACKET ;
interpolation : COMPUTE expression RBRACE ;
identifier : NAME | CHR ;

expression : first=product (operators+=(PLUS | MINUS) rest+=product)* ;
product : first=operand (operators+=(STAR | SLASH) rest+=operand)* ;

operand
    : BINARY                       # binaryOperand
    | DECIMAL                      # decimalOperand
    | identifier                   # constantOperand
    | CHR LPAREN expression RPAREN # characterOperand
    | LPAREN expression RPAREN     # groupedOperand
    | interpolation                # computedOperand
    ;

COMPUTE : '?{' ;
ARROW : '->' ;
LBRACKET : '[' ;
RBRACKET : ']' ;
RBRACE : '}' ;
LPAREN : '(' ;
RPAREN : ')' ;
SEMICOLON : ';' ;
PLUS : '+' ;
MINUS : '-' ;
STAR : '*' ;
SLASH : '/' ;
CHR : 'chr' ;
BINARY : '0' [bB] [01]+ ;
DECIMAL : [0-9]+ ;
NAME : [a-z]+ ;
STRING : '"' ( '\\' ["\\nrt] | ~["\\\r\n] )* '"' ;

COMMENT : '{#' .*? '#}' -> skip ;
WHITESPACE : [ \t\r\n]+ -> skip ;
