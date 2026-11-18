-- Local test database only (database buspass_test, user bususer - see README)
DROP TABLE IF EXISTS bus_pass;
CREATE TABLE bus_pass (
    pass_id    VARCHAR(10)  NOT NULL,
    reg_no     CHAR(9)      NOT NULL,
    name       VARCHAR(60)  NOT NULL,
    route_no   INT          NOT NULL,
    boarding   VARCHAR(60)  NOT NULL,
    valid_till DATE         NOT NULL,
    amount     DECIMAL(8,2) NOT NULL,
    PRIMARY KEY (pass_id),
    INDEX idx_route (route_no)
) ENGINE=InnoDB;
