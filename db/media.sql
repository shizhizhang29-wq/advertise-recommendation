CREATE TABLE stories(id serial PRIMARY KEY, author text,section text,title text,body text,image text,likes int DEFAULT 0);
CREATE TABLE reactions(visitor text,story int REFERENCES stories,PRIMARY KEY(visitor,story));
CREATE TABLE receipts(delivery uuid, kind text,fee numeric(14,6),created timestamptz DEFAULT now(),PRIMARY KEY(delivery,kind));
