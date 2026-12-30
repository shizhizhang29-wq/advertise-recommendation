CREATE TABLE products(id serial PRIMARY KEY,title text NOT NULL,description text NOT NULL,category text NOT NULL,image text NOT NULL,price numeric(10,2) CHECK(price>0),active boolean DEFAULT true);
CREATE TABLE history(id bigserial PRIMARY KEY,visitor text,product int REFERENCES products,created timestamptz DEFAULT now());
